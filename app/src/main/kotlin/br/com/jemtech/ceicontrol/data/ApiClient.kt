package br.com.jemtech.ceicontrol.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Estado de login observado pela interface. */
sealed interface EstadoSessao {
  data object Verificando : EstadoSessao
  data object Deslogado : EstadoSessao
  data class Logado(val usuario: Usuario) : EstadoSessao
}

/**
 * Cliente da API do CEIControl.
 * - Toda requisição vai com `X-Client-Type: mobile`: o refresh token volta no corpo.
 * - Access token só em memória; refresh token cifrado no [TokenStore].
 * - 401 → renova a sessão UMA vez (mutex = single-flight) e repete a requisição.
 *   Dois refreshes simultâneos com o mesmo token fariam a API derrubar a sessão
 *   (detecção de reuso), por isso o mutex é obrigatório.
 */
class ApiClient(private val baseUrl: String, private val tokens: TokenStore) {
  private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }
  private val http = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .build()
  private val tipoJson = "application/json; charset=utf-8".toMediaType()

  @Volatile private var accessToken: String? = null
  private val mutexRefresh = Mutex()

  private val _estado = MutableStateFlow<EstadoSessao>(EstadoSessao.Verificando)
  val estado: StateFlow<EstadoSessao> = _estado.asStateFlow()

  // ------------------------------------------------------------------ sessão

  /** Ao abrir o app: tenta restaurar a sessão com o refresh token salvo. */
  suspend fun restaurarSessao() {
    if (tokens.ler() == null) {
      _estado.value = EstadoSessao.Deslogado
      return
    }
    try {
      renovar(tokenQueFalhou = null)
    } catch (e: Exception) {
      // Sem internet ou servidor instável ao abrir: vai para o login, mas SEM apagar
      // o token salvo (na próxima abertura tenta de novo)
      _estado.value = EstadoSessao.Deslogado
    }
  }

  suspend fun login(email: String, senha: String): Usuario {
    val corpo = buildJsonObject { put("email", email); put("senha", senha) }
    val sessao = enviar("POST", "auth/login", corpo, SessaoMobile.serializer(), autenticar = false)
    aplicar(sessao)
    return sessao.usuario
  }

  suspend fun logout() {
    val rt = tokens.ler()
    try {
      if (rt != null) {
        // A API responde { success: true, data: null }: aqui só importa revogar o token
        val req = Request.Builder()
          .url(baseUrl + "auth/logout")
          .header("X-Client-Type", "mobile")
          .post(buildJsonObject { put("refreshToken", rt) }.toString().toRequestBody(tipoJson))
          .build()
        withContext(Dispatchers.IO) { http.newCall(req).execute().close() }
      }
    } catch (_: Exception) {
      // mesmo sem resposta da API, a sessão local é encerrada
    } finally {
      encerrarLocal()
    }
  }

  private fun aplicar(sessao: SessaoMobile) {
    tokens.salvar(sessao.refreshToken)
    accessToken = sessao.accessToken
    _estado.value = EstadoSessao.Logado(sessao.usuario)
  }

  private fun encerrarLocal() {
    tokens.limpar()
    accessToken = null
    _estado.value = EstadoSessao.Deslogado
  }

  /**
   * Renova a sessão. Se outra corrotina já renovou enquanto esta esperava o mutex
   * (o access token mudou), não renova de novo: só devolve true para repetir.
   */
  private suspend fun renovar(tokenQueFalhou: String?): Boolean = mutexRefresh.withLock {
    if (tokenQueFalhou != null && accessToken != null && accessToken != tokenQueFalhou) return@withLock true
    val rt = tokens.ler() ?: run { encerrarLocal(); return@withLock false }
    try {
      val sessao = enviar(
        "POST", "auth/refresh", buildJsonObject { put("refreshToken", rt) },
        SessaoMobile.serializer(), autenticar = false,
      )
      aplicar(sessao)
      true
    } catch (e: ApiException) {
      // Só um 401 significa "refresh inválido/expirado/revogado": aí sim encerra a sessão.
      // Erro de servidor (ex.: 502 do Railway num deploy) não pode deslogar quem está
      // apresentando: repassa o erro e a tela mostra "tentar de novo".
      if (e.status == 401) {
        encerrarLocal()
        false
      } else {
        throw e
      }
    }
  }

  // ------------------------------------------------------------------ HTTP

  /** Requisição + resposta já decodificada do envelope `{ success, data }`. */
  private suspend fun <T> enviar(
    metodo: String,
    caminho: String,
    corpo: JsonObject?,
    serializador: KSerializer<T>,
    autenticar: Boolean = true,
  ): T {
    val (status, texto) = executar(metodo, caminho, corpo, autenticar)
    val env = json.decodeFromString(Envelope.serializer(serializador), texto)
    return env.data ?: throw ApiException(status, "RESPOSTA_VAZIA", "Resposta vazia do servidor.")
  }

  /** Requisição sem corpo de resposta (ex.: DELETE → 204). */
  private suspend fun semResposta(metodo: String, caminho: String) {
    executar(metodo, caminho, null, autenticar = true)
  }

  /** Faz a requisição; 401 → renova a sessão e repete uma vez; erro → ApiException. */
  private suspend fun executar(
    metodo: String,
    caminho: String,
    corpo: JsonObject?,
    autenticar: Boolean,
    repetindo: Boolean = false,
  ): Pair<Int, String> {
    val tokenUsado = accessToken
    val req = Request.Builder()
      .url(baseUrl + caminho)
      .header("X-Client-Type", "mobile")
      .header("Accept", "application/json")
      .apply { if (autenticar && tokenUsado != null) header("Authorization", "Bearer $tokenUsado") }
      .method(metodo, corpo?.toString()?.toRequestBody(tipoJson) ?: if (metodo == "GET") null else ByteArray(0).toRequestBody(tipoJson))
      .build()

    val (status, texto) = withContext(Dispatchers.IO) {
      http.newCall(req).execute().use { it.code to (it.body?.string().orEmpty()) }
    }

    if (status in 200..299) return status to texto

    val erro = runCatching { json.decodeFromString(Envelope.serializer(JsonObject.serializer()), texto).error }.getOrNull()
    if (status == 401 && autenticar && !repetindo) {
      if (renovar(tokenUsado)) return executar(metodo, caminho, corpo, autenticar, repetindo = true)
    }
    throw ApiException(
      status,
      erro?.code ?: "ERRO_$status",
      erro?.message ?: "Erro inesperado ($status).",
      erro?.details.orEmpty().associate { it.campo to it.mensagem },
    )
  }

  // ------------------------------------------------------------------ endpoints

  suspend fun eventos(): List<Evento> =
    enviar("GET", "eventos?limit=200", null, ListSerializer(Evento.serializer()))

  suspend fun contatos(): List<Contato> =
    enviar("GET", "mensagens/contatos", null, ListSerializer(Contato.serializer()))

  suspend fun conversa(contatoId: Int, depois: Int? = null): Conversa =
    enviar("GET", "mensagens/conversas/$contatoId" + (depois?.let { "?depois=$it" } ?: ""), null, Conversa.serializer())

  suspend fun enviarMensagem(contatoId: Int, texto: String): Mensagem =
    enviar("POST", "mensagens/conversas/$contatoId", buildJsonObject { put("mensagem", texto) }, Mensagem.serializer())

  suspend fun produtos(): List<Produto> = enviar("GET", "produtos?limit=100", null, ListSerializer(Produto.serializer()))
  suspend fun servicos(): List<Servico> = enviar("GET", "servicos?limit=100", null, ListSerializer(Servico.serializer()))
  suspend fun fornecedores(): List<Fornecedor> = enviar("GET", "fornecedores?limit=100", null, ListSerializer(Fornecedor.serializer()))
  suspend fun usuarios(): List<Usuario> = enviar("GET", "usuarios?limit=100", null, ListSerializer(Usuario.serializer()))

  // ---------- cadastro, edição e exclusão (as permissões são conferidas pela API) ----------

  /** Cria (id nulo) ou atualiza (id) um registro; o corpo vai como JSON. */
  private suspend fun <T> salvar(recurso: String, id: Int?, corpo: JsonObject, s: KSerializer<T>): T =
    if (id == null) enviar("POST", recurso, corpo, s) else enviar("PUT", "$recurso/$id", corpo, s)

  suspend fun excluir(recurso: String, id: Int) = semResposta("DELETE", "$recurso/$id")

  suspend fun salvarEvento(id: Int?, titulo: String, descricao: String, data: String, hora: String, local: String, publico: String): Evento =
    salvar(
      "eventos", id,
      buildJsonObject {
        put("titulo", titulo); put("descricao", descricao); put("dataEvento", data)
        put("horaEvento", hora); put("local", local); put("publicoAlvo", publico)
      },
      Evento.serializer(),
    )

  suspend fun salvarProduto(id: Int?, nome: String, descricao: String, preco: String, quantidade: String): Produto =
    salvar(
      "produtos", id,
      buildJsonObject { put("nome", nome); put("descricao", descricao); put("preco", preco); put("quantidade", quantidade) },
      Produto.serializer(),
    )

  suspend fun salvarServico(id: Int?, nome: String, descricao: String, preco: String): Servico =
    salvar("servicos", id, buildJsonObject { put("nome", nome); put("descricao", descricao); put("preco", preco) }, Servico.serializer())

  suspend fun salvarFornecedor(id: Int?, nome: String, cnpj: String, email: String, telefone: String): Fornecedor =
    salvar(
      "fornecedores", id,
      buildJsonObject { put("nome", nome); put("cnpj", cnpj); put("email", email); put("telefone", telefone) },
      Fornecedor.serializer(),
    )

  /** Senha vazia na edição = mantém a atual (igual ao site). */
  suspend fun salvarUsuario(id: Int?, nome: String, email: String, perfil: String, senha: String): Usuario =
    salvar(
      "usuarios", id,
      buildJsonObject { put("nome", nome); put("email", email); put("perfil", perfil); put("senha", senha) },
      Usuario.serializer(),
    )
}

/** Mensagem amigável para qualquer erro de rede/API. */
fun Throwable.mensagemAmigavel(): String = when (this) {
  is ApiException -> message ?: "Erro inesperado."
  is IOException -> "Sem conexão com o servidor. Verifique a internet."
  else -> "Erro inesperado. Tente novamente."
}

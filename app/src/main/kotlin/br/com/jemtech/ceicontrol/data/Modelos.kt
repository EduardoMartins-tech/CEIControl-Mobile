package br.com.jemtech.ceicontrol.data

import kotlinx.serialization.Serializable

// Espelham o JSON da API (CEIControl-Node). Campos opcionais com valor padrão
// para o app não quebrar se a API passar a mandar algo a mais ou a menos.

@Serializable
data class Usuario(val id: Int, val nome: String, val email: String = "", val perfil: String)

/** Resposta do login/refresh com `X-Client-Type: mobile`: o refresh token vem no corpo. */
@Serializable
data class SessaoMobile(val accessToken: String, val refreshToken: String, val usuario: Usuario)

@Serializable
data class Autor(val id: Int, val nome: String)

@Serializable
data class Evento(
  val id: Int,
  val titulo: String,
  val descricao: String? = null,
  val dataEvento: String, // "AAAA-MM-DD"
  val horaEvento: String? = null, // "HH:MM"
  val local: String? = null,
  val publicoAlvo: String = "Geral", // "Pais" | "Funcionarios" | "Geral"
  val autor: Autor? = null,
  val podeEditar: Boolean = false,
  val podeExcluir: Boolean = false,
)

@Serializable
data class Contato(val id: Int, val nome: String, val perfil: String)

@Serializable
data class Mensagem(
  val id: Int,
  val mensagem: String,
  val dataEnvio: String? = null, // ISO em UTC
  val enviada: Boolean,
)

@Serializable
data class Conversa(val contato: Contato, val mensagens: List<Mensagem>)

@Serializable
data class Produto(
  val id: Int,
  val nome: String,
  val descricao: String? = null,
  val preco: String? = null, // "25.90"
  val quantidade: Int = 0,
)

@Serializable
data class Servico(val id: Int, val nome: String, val descricao: String? = null, val preco: String? = null)

@Serializable
data class Fornecedor(
  val id: Int,
  val nome: String,
  val cnpj: String,
  val email: String? = null,
  val telefone: String? = null,
)

// ---------- envelope padrão da API ----------

@Serializable
data class Detalhe(val campo: String, val mensagem: String)

@Serializable
data class ErroApi(val code: String, val message: String, val details: List<Detalhe> = emptyList())

@Serializable
data class Envelope<T>(val success: Boolean, val data: T? = null, val error: ErroApi? = null)

/** Erro vindo da API (4xx/5xx) já com a mensagem em português do servidor. */
class ApiException(
  val status: Int,
  val codigo: String,
  mensagem: String,
  /** Erros por campo vindos da API (422), ex.: "cnpj" -> "O CNPJ deve ter 14 dígitos." */
  val campos: Map<String, String> = emptyMap(),
) : Exception(mensagem)

// ---------- rótulos usados nas telas ----------

val ROTULO_PERFIL = mapOf("admin" to "Gestor Escolar", "usuario" to "Educador", "cliente" to "Responsável")
val ROTULO_CHAT = mapOf("admin" to "Direção", "usuario" to "Professor(a)", "cliente" to "Responsável")
val ROTULO_PUBLICO = mapOf("Geral" to "Geral (todos)", "Pais" to "Apenas pais", "Funcionarios" to "Apenas funcionários")

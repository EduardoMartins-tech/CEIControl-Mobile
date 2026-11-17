package br.com.jemtech.ceicontrol.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import br.com.jemtech.ceicontrol.data.ApiClient
import br.com.jemtech.ceicontrol.data.ApiException
import br.com.jemtech.ceicontrol.data.Fornecedor
import br.com.jemtech.ceicontrol.data.Produto
import br.com.jemtech.ceicontrol.data.ROTULO_PERFIL
import br.com.jemtech.ceicontrol.data.Servico
import br.com.jemtech.ceicontrol.data.Usuario
import br.com.jemtech.ceicontrol.data.mensagemAmigavel
import kotlinx.coroutines.launch

// ===================================================================== base comum

/**
 * Estado de um formulário de cadastro/edição: erros por campo, erro geral e
 * "salvando". [executar] roda a ação na API e distribui os erros que ela devolver.
 */
class EstadoFormulario {
  val erros = mutableStateMapOf<String, String>()
  var erroGeral by mutableStateOf<String?>(null)
  var ocupado by mutableStateOf(false)

  suspend fun executar(acao: suspend () -> Unit): Boolean {
    erros.clear()
    erroGeral = null
    ocupado = true
    return try {
      acao()
      true
    } catch (e: ApiException) {
      erros.putAll(e.campos)
      // 409 (ex.: e-mail/CNPJ duplicado) vem sem "campo": mostra embaixo do botão
      if (e.campos.isEmpty()) erroGeral = e.message
      false
    } catch (e: Exception) {
      erroGeral = e.mensagemAmigavel()
      false
    } finally {
      ocupado = false
    }
  }
}

/**
 * Moldura dos formulários: campos, botão salvar e, na edição, "Excluir" com
 * confirmação (exclusão não tem volta).
 */
@Composable
fun Formulario(
  titulo: String,
  onVoltar: () -> Unit,
  estado: EstadoFormulario,
  rotuloSalvar: String,
  onSalvar: () -> Unit,
  nomeParaExcluir: String? = null,
  onExcluir: (() -> Unit)? = null,
  campos: @Composable () -> Unit,
) {
  var confirmando by remember { mutableStateOf(false) }

  if (confirmando && onExcluir != null) {
    AlertDialog(
      onDismissRequest = { confirmando = false },
      title = { Text("Excluir?") },
      text = { Text("Tem certeza que deseja excluir \"${nomeParaExcluir.orEmpty()}\"? Esta ação não pode ser desfeita.") },
      confirmButton = {
        TextButton(onClick = { confirmando = false; onExcluir() }) {
          Text("Excluir", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = { TextButton(onClick = { confirmando = false }) { Text("Cancelar") } },
    )
  }

  Tela(titulo = titulo, onVoltar = onVoltar) { padding ->
    Column(
      Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      campos()
      estado.erroGeral?.let { Text(it, color = MaterialTheme.colorScheme.error) }
      Button(onClick = onSalvar, enabled = !estado.ocupado, modifier = Modifier.fillMaxWidth().height(48.dp)) {
        Text(if (estado.ocupado) "Salvando…" else rotuloSalvar)
      }
      if (onExcluir != null) {
        OutlinedButton(
          onClick = { confirmando = true },
          enabled = !estado.ocupado,
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) { Text("Excluir") }
      }
    }
  }
}

/** Campo de texto com o erro da API embaixo dele. */
@Composable
fun Campo(
  valor: String,
  onMudar: (String) -> Unit,
  rotulo: String,
  erro: String?,
  teclado: KeyboardType = KeyboardType.Text,
  linhas: Int = 1,
  senha: Boolean = false,
  dica: String? = null,
) {
  // Guarda o cursor junto do texto. Quando quem chama altera o que foi digitado
  // (máscara de CNPJ, hora 14:30, só dígitos), o cursor vai para o fim; sem isso
  // ele fica antes da pontuação inserida e os dígitos seguintes saem fora de ordem.
  var digitado by remember { mutableStateOf(TextFieldValue(valor, TextRange(valor.length))) }
  val mostrado = if (digitado.text == valor) digitado else TextFieldValue(valor, TextRange(valor.length))
  OutlinedTextField(
    value = mostrado,
    onValueChange = { digitado = it; onMudar(it.text) },
    label = { Text(rotulo) },
    placeholder = dica?.let { { Text(it) } },
    isError = erro != null,
    supportingText = erro?.let { { Text(it) } },
    singleLine = linhas == 1,
    minLines = linhas,
    keyboardOptions = KeyboardOptions(keyboardType = teclado),
    visualTransformation = if (senha) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
    modifier = Modifier.fillMaxWidth(),
  )
}

// ===================================================================== produto

@Composable
fun ProdutoFormScreen(api: ApiClient, produto: Produto?, onVoltar: () -> Unit, onConcluido: () -> Unit) {
  val estado = remember { EstadoFormulario() }
  val escopo = rememberCoroutineScope()
  var nome by remember { mutableStateOf(produto?.nome.orEmpty()) }
  var descricao by remember { mutableStateOf(produto?.descricao.orEmpty()) }
  var preco by remember { mutableStateOf(produto?.preco.orEmpty().replace('.', ',')) } // "12.50" → "12,50"
  var quantidade by remember { mutableStateOf(produto?.quantidade?.toString().orEmpty()) }

  Formulario(
    titulo = if (produto == null) "Novo Produto" else "Editar Produto",
    onVoltar = onVoltar,
    estado = estado,
    rotuloSalvar = if (produto == null) "Cadastrar produto" else "Salvar alterações",
    onSalvar = {
      escopo.launch {
        val ok = estado.executar {
          api.salvarProduto(produto?.id, nome.trim(), descricao.trim(), preco.trim().replace(',', '.'), quantidade.trim())
        }
        if (ok) onConcluido()
      }
    },
    nomeParaExcluir = produto?.nome,
    onExcluir = produto?.let { p -> { escopo.launch { if (estado.executar { api.excluir("produtos", p.id) }) onConcluido() } } },
  ) {
    Campo(nome, { nome = it }, "Nome do produto", estado.erros["nome"], dica = "Ex: Caderno de Desenho")
    Campo(descricao, { descricao = it }, "Descrição (opcional)", estado.erros["descricao"], linhas = 2)
    Campo(preco, { preco = it }, "Preço (R$)", estado.erros["preco"], KeyboardType.Decimal, dica = "0,00")
    Campo(quantidade, { quantidade = it.filter(Char::isDigit) }, "Quantidade em estoque", estado.erros["quantidade"], KeyboardType.Number)
  }
}

// ===================================================================== serviço

@Composable
fun ServicoFormScreen(api: ApiClient, servico: Servico?, onVoltar: () -> Unit, onConcluido: () -> Unit) {
  val estado = remember { EstadoFormulario() }
  val escopo = rememberCoroutineScope()
  var nome by remember { mutableStateOf(servico?.nome.orEmpty()) }
  var descricao by remember { mutableStateOf(servico?.descricao.orEmpty()) }
  var preco by remember { mutableStateOf(servico?.preco.orEmpty().replace('.', ',')) }

  Formulario(
    titulo = if (servico == null) "Novo Serviço" else "Editar Serviço",
    onVoltar = onVoltar,
    estado = estado,
    rotuloSalvar = if (servico == null) "Cadastrar serviço" else "Salvar alterações",
    onSalvar = {
      escopo.launch {
        val ok = estado.executar { api.salvarServico(servico?.id, nome.trim(), descricao.trim(), preco.trim().replace(',', '.')) }
        if (ok) onConcluido()
      }
    },
    nomeParaExcluir = servico?.nome,
    onExcluir = servico?.let { s -> { escopo.launch { if (estado.executar { api.excluir("servicos", s.id) }) onConcluido() } } },
  ) {
    Campo(nome, { nome = it }, "Nome do serviço", estado.erros["nome"], dica = "Ex: Manutenção do parquinho")
    Campo(descricao, { descricao = it }, "Descrição (opcional)", estado.erros["descricao"], linhas = 2)
    Campo(preco, { preco = it }, "Preço estimado (R$)", estado.erros["preco"], KeyboardType.Decimal, dica = "0,00")
  }
}

// ===================================================================== fornecedor

/** Máscara 00.000.000/0000-00 enquanto digita (a API também aceita sem pontuação). */
private fun mascaraCnpj(v: String): String {
  val d = v.filter(Char::isDigit).take(14)
  val sb = StringBuilder()
  d.forEachIndexed { i, c ->
    when (i) { 2, 5 -> sb.append('.'); 8 -> sb.append('/'); 12 -> sb.append('-') }
    sb.append(c)
  }
  return sb.toString()
}

@Composable
fun FornecedorFormScreen(api: ApiClient, fornecedor: Fornecedor?, onVoltar: () -> Unit, onConcluido: () -> Unit) {
  val estado = remember { EstadoFormulario() }
  val escopo = rememberCoroutineScope()
  var nome by remember { mutableStateOf(fornecedor?.nome.orEmpty()) }
  var cnpj by remember { mutableStateOf(fornecedor?.cnpj.orEmpty()) }
  var email by remember { mutableStateOf(fornecedor?.email.orEmpty()) }
  var telefone by remember { mutableStateOf(fornecedor?.telefone.orEmpty()) }

  Formulario(
    titulo = if (fornecedor == null) "Novo Fornecedor" else "Editar Fornecedor",
    onVoltar = onVoltar,
    estado = estado,
    rotuloSalvar = if (fornecedor == null) "Cadastrar fornecedor" else "Salvar alterações",
    onSalvar = {
      escopo.launch {
        val ok = estado.executar { api.salvarFornecedor(fornecedor?.id, nome.trim(), cnpj, email.trim(), telefone.trim()) }
        if (ok) onConcluido()
      }
    },
    nomeParaExcluir = fornecedor?.nome,
    onExcluir = fornecedor?.let { f -> { escopo.launch { if (estado.executar { api.excluir("fornecedores", f.id) }) onConcluido() } } },
  ) {
    Campo(nome, { nome = it }, "Razão social / nome", estado.erros["nome"], dica = "Ex: Papelaria Central")
    Campo(cnpj, { cnpj = mascaraCnpj(it) }, "CNPJ", estado.erros["cnpj"], KeyboardType.Number, dica = "00.000.000/0000-00")
    Campo(email, { email = it }, "E-mail (opcional)", estado.erros["email"], KeyboardType.Email)
    Campo(telefone, { telefone = it }, "Telefone (opcional)", estado.erros["telefone"], KeyboardType.Phone, dica = "(11) 0000-0000")
  }
}

// ===================================================================== usuário

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun UsuarioFormScreen(api: ApiClient, usuario: Usuario?, meuId: Int, onVoltar: () -> Unit, onConcluido: () -> Unit) {
  val estado = remember { EstadoFormulario() }
  val escopo = rememberCoroutineScope()
  var nome by remember { mutableStateOf(usuario?.nome.orEmpty()) }
  var email by remember { mutableStateOf(usuario?.email.orEmpty()) }
  var perfil by remember { mutableStateOf(usuario?.perfil ?: "") }
  var senha by remember { mutableStateOf("") }
  val souEu = usuario?.id == meuId

  Formulario(
    titulo = if (usuario == null) "Novo Usuário" else "Editar Usuário",
    onVoltar = onVoltar,
    estado = estado,
    rotuloSalvar = if (usuario == null) "Cadastrar usuário" else "Salvar alterações",
    onSalvar = {
      if (perfil.isBlank()) {
        estado.erros["perfil"] = "Selecione um perfil."
      } else {
        escopo.launch {
          val ok = estado.executar { api.salvarUsuario(usuario?.id, nome.trim(), email.trim(), perfil, senha.trim()) }
          if (ok) onConcluido()
        }
      }
    },
    nomeParaExcluir = usuario?.nome,
    // Igual ao site: ninguém exclui a própria conta
    onExcluir = if (usuario == null || souEu) null else { { escopo.launch { if (estado.executar { api.excluir("usuarios", usuario.id) }) onConcluido() } } },
  ) {
    Campo(nome, { nome = it }, "Nome completo", estado.erros["nome"])
    Campo(email, { email = it }, "E-mail", estado.erros["email"], KeyboardType.Email)
    Campo(
      senha, { senha = it },
      if (usuario == null) "Senha" else "Nova senha (deixe em branco para manter)",
      estado.erros["senha"], KeyboardType.Password, senha = true,
    )
    Text(
      "A senha precisa ter 6 caracteres, uma letra maiúscula e um número.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text("Perfil de acesso", style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf("admin", "usuario", "cliente").forEach { p ->
        FilterChip(
          selected = perfil == p,
          onClick = { if (!souEu) perfil = p },
          enabled = !souEu,
          label = { Text(ROTULO_PERFIL[p] ?: p) },
        )
      }
    }
    if (souEu) {
      Text("Você não pode alterar o seu próprio perfil.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    estado.erros["perfil"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
  }
}

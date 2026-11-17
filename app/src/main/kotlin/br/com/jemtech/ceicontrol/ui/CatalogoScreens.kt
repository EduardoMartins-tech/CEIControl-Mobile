package br.com.jemtech.ceicontrol.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.jemtech.ceicontrol.data.ApiClient
import br.com.jemtech.ceicontrol.data.Fornecedor
import br.com.jemtech.ceicontrol.data.Produto
import br.com.jemtech.ceicontrol.data.Servico
import br.com.jemtech.ceicontrol.data.mensagemAmigavel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Admin: cadastra, edita e exclui (toque no item / botão "+"). Educador: só consulta.

data class Catalogo(val produtos: List<Produto>, val servicos: List<Servico>)

class ProdutosViewModel(private val api: ApiClient) : ViewModel() {
  private val _carga = MutableStateFlow<Carga<Catalogo>>(Carga.Carregando)
  val carga = _carga.asStateFlow()

  fun carregar() {
    if (_carga.value !is Carga.Ok) _carga.value = Carga.Carregando
    viewModelScope.launch {
      _carga.value = try {
        val p = async { api.produtos() }
        val s = async { api.servicos() }
        Carga.Ok(Catalogo(p.await(), s.await()))
      } catch (e: Exception) {
        Carga.Erro(e.mensagemAmigavel())
      }
    }
  }
}

@Composable
fun ProdutosScreen(
  api: ApiClient,
  perfil: String,
  onVoltar: () -> Unit,
  onEditarProduto: (Produto?) -> Unit,
  onEditarServico: (Servico?) -> Unit,
) {
  val vm: ProdutosViewModel = viewModel(key = "produtos") { ProdutosViewModel(api) }
  val carga by vm.carga.collectAsStateWithLifecycle()
  LaunchedEffect(Unit) { vm.carregar() } // recarrega ao voltar de um cadastro/edição
  // Igual ao site: o educador só consulta; o admin cadastra, edita e exclui
  val admin = perfil == "admin"

  Tela(titulo = if (perfil == "admin") "Produtos e Serviços" else "Materiais", onVoltar = onVoltar, principal = true) { padding ->
    Box(Modifier.padding(padding).fillMaxSize()) {
      ConteudoCarga(carga, onTentarDeNovo = vm::carregar) { cat ->
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          item { Secao("Estoque de produtos", acao = if (admin) ({ onEditarProduto(null) }) else null, rotuloAcao = "Produto") }
          if (cat.produtos.isEmpty()) item { Text("Nenhum produto cadastrado.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
          items(cat.produtos, key = { "p${it.id}" }) { p ->
            ItemCatalogo(p.nome, p.descricao, formatarPreco(p.preco), onClick = if (admin) ({ onEditarProduto(p) }) else null) {
              val cores = MaterialTheme.colorScheme
              val (fundo, cor) = when {
                p.quantidade == 0 -> cores.error.copy(alpha = 0.15f) to cores.error
                p.quantidade < 10 -> cores.tertiaryContainer to cores.tertiary
                else -> cores.primaryContainer to cores.primary
              }
              Etiqueta("${p.quantidade} un.", fundo, cor)
            }
          }
          item { Secao("Serviços", Modifier.padding(top = 16.dp), acao = if (admin) ({ onEditarServico(null) }) else null, rotuloAcao = "Serviço") }
          if (cat.servicos.isEmpty()) item { Text("Nenhum serviço cadastrado.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
          items(cat.servicos, key = { "s${it.id}" }) { s ->
            ItemCatalogo(s.nome, s.descricao, formatarPreco(s.preco), onClick = if (admin) ({ onEditarServico(s) }) else null)
          }
        }
      }
    }
  }
}

@Composable
private fun Secao(texto: String, modifier: Modifier = Modifier, acao: (() -> Unit)? = null, rotuloAcao: String = "") {
  Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
    if (acao != null) {
      androidx.compose.material3.FilledTonalButton(onClick = acao) {
        Icone(br.com.jemtech.ceicontrol.R.drawable.ic_plus, tamanho = 16.dp)
        Text(rotuloAcao, modifier = Modifier.padding(start = 6.dp))
      }
    }
  }
}

@Composable
private fun ItemCatalogo(nome: String, descricao: String?, preco: String, onClick: (() -> Unit)? = null, extra: @Composable () -> Unit = {}) {
  Card(
    onClick = { onClick?.invoke() },
    enabled = onClick != null,
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface,
      disabledContainerColor = MaterialTheme.colorScheme.surface,
      disabledContentColor = MaterialTheme.colorScheme.onSurface,
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
      Column(Modifier.weight(1f)) {
        Text(nome, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        descricao?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
      }
      Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(preco, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        extra()
      }
    }
  }
}

// ------------------------------------------------------------------ fornecedores

class FornecedoresViewModel(private val api: ApiClient) : ViewModel() {
  private val _carga = MutableStateFlow<Carga<List<Fornecedor>>>(Carga.Carregando)
  val carga = _carga.asStateFlow()

  fun carregar() {
    if (_carga.value !is Carga.Ok) _carga.value = Carga.Carregando
    viewModelScope.launch {
      _carga.value = try { Carga.Ok(api.fornecedores()) } catch (e: Exception) { Carga.Erro(e.mensagemAmigavel()) }
    }
  }
}

@Composable
fun FornecedoresScreen(api: ApiClient, onVoltar: () -> Unit, onEditar: (Fornecedor?) -> Unit) {
  val vm: FornecedoresViewModel = viewModel(key = "fornecedores") { FornecedoresViewModel(api) }
  val carga by vm.carga.collectAsStateWithLifecycle()
  LaunchedEffect(Unit) { vm.carregar() }

  Tela(
    titulo = "Fornecedores",
    onVoltar = onVoltar,
    principal = true,
    botaoFlutuante = { BotaoNovo("Novo fornecedor") { onEditar(null) } },
  ) { padding ->
    Box(Modifier.padding(padding).fillMaxSize()) {
      ConteudoCarga(carga, onTentarDeNovo = vm::carregar) { lista ->
        if (lista.isEmpty()) Vazio("Nenhum fornecedor cadastrado.")
        else LazyColumn(contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          items(lista, key = { it.id }) { f ->
            Card(
              onClick = { onEditar(f) },
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
              Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(f.nome, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("CNPJ ${f.cnpj}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                f.email?.let { LinhaComIcone(br.com.jemtech.ceicontrol.R.drawable.ic_mail, it) }
                f.telefone?.let { LinhaComIcone(br.com.jemtech.ceicontrol.R.drawable.ic_phone, it) }
              }
            }
          }
        }
      }
    }
  }
}

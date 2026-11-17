package br.com.jemtech.ceicontrol

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

// Telas da área logada. @Serializable para a pilha sobreviver a rotação/processo.
@Serializable data object Painel : NavKey
@Serializable data object Agenda : NavKey
@Serializable data object Contatos : NavKey
@Serializable data class Conversa(val id: Int, val nome: String, val perfil: String) : NavKey
@Serializable data object Produtos : NavKey
@Serializable data object Fornecedores : NavKey
@Serializable data object Usuarios : NavKey

// Formulários: objeto nulo = cadastrar; preenchido = editar
@Serializable data class FormEvento(val evento: br.com.jemtech.ceicontrol.data.Evento? = null) : NavKey
@Serializable data class FormProduto(val produto: br.com.jemtech.ceicontrol.data.Produto? = null) : NavKey
@Serializable data class FormServico(val servico: br.com.jemtech.ceicontrol.data.Servico? = null) : NavKey
@Serializable data class FormFornecedor(val fornecedor: br.com.jemtech.ceicontrol.data.Fornecedor? = null) : NavKey
@Serializable data class FormUsuario(val usuario: br.com.jemtech.ceicontrol.data.Usuario? = null) : NavKey

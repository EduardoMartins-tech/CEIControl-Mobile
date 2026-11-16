package br.com.jemtech.ceicontrol

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

// Telas da área logada. @Serializable para a pilha sobreviver a rotação/processo.
@Serializable data object Painel : NavKey
@Serializable data object Agenda : NavKey
@Serializable data object NovoEvento : NavKey
@Serializable data object Contatos : NavKey
@Serializable data class Conversa(val id: Int, val nome: String, val perfil: String) : NavKey
@Serializable data object Produtos : NavKey
@Serializable data object Fornecedores : NavKey
@Serializable data object Usuarios : NavKey

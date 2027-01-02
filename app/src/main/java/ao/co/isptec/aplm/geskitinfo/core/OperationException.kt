package ao.co.isptec.aplm.geskitinfo.core

/** Operação recusada, pelo servidor ou por uma regra verificada na app, com a mensagem pronta a mostrar. */
open class OperationException(override val message: String) : Exception(message)

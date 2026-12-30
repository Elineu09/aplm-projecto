package ao.co.isptec.aplm.geskitinfo.data.model

private const val DAY_MS = 24L * 60 * 60 * 1000

/** RN15: num pedido devolvido conta a hora da recepção; nos outros, a hora actual. */
fun deliveryStatus(dueAt: Long, returnedAt: Long?, now: Long): DeliveryStatus =
    if ((returnedAt ?: now) > dueAt) DeliveryStatus.ATRASADA else DeliveryStatus.NORMAL

/** Dias de atraso, no mínimo 1 quando a entrega está atrasada e 0 quando não está. */
fun overdueDays(dueAt: Long, returnedAt: Long?, now: Long): Int =
    if (deliveryStatus(dueAt, returnedAt, now) == DeliveryStatus.NORMAL) 0
    else (((returnedAt ?: now) - dueAt) / DAY_MS).toInt().coerceAtLeast(1)

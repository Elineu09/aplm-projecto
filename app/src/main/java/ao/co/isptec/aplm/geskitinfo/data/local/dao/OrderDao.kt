package ao.co.isptec.aplm.geskitinfo.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import ao.co.isptec.aplm.geskitinfo.data.local.entity.OrderEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.OrderEventEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.OrderItemEntity
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
abstract class OrderDao {

    @Transaction
    @Query("SELECT * FROM orders ORDER BY registeredAt DESC")
    abstract fun observeAll(): Flow<List<OrderWithItems>>

    /** Histórico de uma pessoa: pedidos por levantar e cancelados não contam. */
    @Transaction
    @Query(
        """SELECT * FROM orders
           WHERE requesterId = :requesterId AND pickedUpAt IS NOT NULL AND cancelledAt IS NULL
           ORDER BY registeredAt DESC""",
    )
    abstract fun observeByRequester(requesterId: Long): Flow<List<OrderWithItems>>

    @Transaction
    @Query("SELECT * FROM orders WHERE id = :id")
    abstract suspend fun findById(id: Long): OrderWithHistory?

    @Query("SELECT EXISTS(SELECT 1 FROM orders WHERE requesterId = :requesterId)")
    abstract suspend fun hasOrders(requesterId: Long): Boolean

    /** Grava pedido, equipamentos e eventos numa só transacção. Devolve o id; o código vem do id. */
    @Transaction
    open suspend fun create(order: OrderEntity, equipmentIds: List<Long>, events: List<OrderEventEntity>): Long {
        val id = insertOrder(order.copy(code = "TMP-${UUID.randomUUID()}"))
        updateCode(id, String.format(Locale.ROOT, "PED-%04d", id))
        insertItems(equipmentIds.map { OrderItemEntity(orderId = id, equipmentId = it) })
        insertEvents(events.map { it.copy(orderId = id) })
        return id
    }

    @Insert
    protected abstract suspend fun insertOrder(order: OrderEntity): Long

    @Query("UPDATE orders SET code = :code WHERE id = :id")
    protected abstract suspend fun updateCode(id: Long, code: String)

    @Insert
    protected abstract suspend fun insertItems(items: List<OrderItemEntity>)

    @Insert
    protected abstract suspend fun insertEvents(events: List<OrderEventEntity>)
}

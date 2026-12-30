package ao.co.isptec.aplm.geskitinfo.data

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import ao.co.isptec.aplm.geskitinfo.data.local.DemoSeeder
import ao.co.isptec.aplm.geskitinfo.data.local.GesKitDatabase
import ao.co.isptec.aplm.geskitinfo.data.local.entity.OrderEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.OrderEventEntity
import ao.co.isptec.aplm.geskitinfo.data.model.AuthResult
import ao.co.isptec.aplm.geskitinfo.data.model.DeliveryStatus
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.OrderEventType
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus
import ao.co.isptec.aplm.geskitinfo.data.model.ProfileRole
import ao.co.isptec.aplm.geskitinfo.data.model.UserProfile
import ao.co.isptec.aplm.geskitinfo.data.repository.LocalAuthRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.LocalOrderRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Repositórios e DAOs com Room em memória. */
@RunWith(AndroidJUnit4::class)
class LocalRepositoriesTest {
    private lateinit var db: GesKitDatabase
    private lateinit var auth: LocalAuthRepository
    private lateinit var orders: LocalOrderRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, GesKitDatabase::class.java)
            .addCallback(DemoSeeder.ReferenceData).build()
        auth = LocalAuthRepository(db.userDao(), DemoSeeder(db.userDao(), db.equipmentDao(), db.orderDao()))
        orders = LocalOrderRepository(db.orderDao(), auth)
    }

    @After
    fun tearDown() = db.close()

    private suspend fun register(email: String) =
        (auth.register("Ana Mbala", email, "Reitoria", "Segura123") as AuthResult.Success).user

    private suspend fun loginTechnician(): UserProfile =
        (auth.login("luis.almeida@isptec.co.ao", "Tecnico123") as AuthResult.Success).user

    private suspend fun awaitOrders(predicate: (List<Order>) -> Boolean) =
        withTimeout(5_000) { orders.orders.first(predicate) }

    @Test
    fun tecnicoInicialEntraComPerfilDeTecnico() = runBlocking {
        assertEquals(ProfileRole.TECNICO, loginTechnician().role)
    }

    @Test
    fun emailUnicoSemDistinguirMaiusculas() = runBlocking {
        register("ana@isptec.co.ao")
        assertTrue(auth.emailExists("ANA@isptec.co.ao"))
        assertTrue(auth.register("Outra", "Ana@isptec.co.ao", "Reitoria", "Segura123") is AuthResult.Failure)
        assertTrue(auth.login("ANA@ISPTEC.CO.AO", "Segura123") is AuthResult.Success)
        assertTrue(auth.login("ana@isptec.co.ao", "Errada123") is AuthResult.Failure)
    }

    @Test
    fun solicitanteSoVeOsSeusPedidosMesmoComNomesIguais() = runBlocking {
        val ana = register("ana@isptec.co.ao")
        val otherAna = register("ana2@isptec.co.ao")
        auth.login("ana@isptec.co.ao", "Segura123")
        val mine = awaitOrders { it.isNotEmpty() }
        assertEquals(3, mine.size)
        assertTrue(mine.all { it.requesterId == ana.id })

        val foreign = db.orderDao().observeByRequester(otherAna.id).first().first().order.id
        assertNull(orders.getOrder(foreign.toString()))
    }

    @Test
    fun tecnicoVeTodosETemUmPedidoEmSeuNome() = runBlocking {
        register("ana@isptec.co.ao")
        register("rui@isptec.co.ao")
        val technician = loginTechnician()
        val all = awaitOrders { it.size == 7 }
        assertEquals(1, all.count { it.requesterId == technician.id })
    }

    @Test
    fun detalheTrazEquipamentosEHistoricoPorOrdem() = runBlocking {
        register("ana@isptec.co.ao")
        auth.login("ana@isptec.co.ao", "Segura123")
        val returned = awaitOrders { it.isNotEmpty() }.single { it.status == OrderStatus.DEVOLVIDO }
        val detail = orders.getOrder(returned.id)!!
        assertEquals(listOf("EQ-0812"), detail.equipment.map { it.code })
        assertEquals(
            listOf(OrderEventType.REGISTADO, OrderEventType.LEVANTADO, OrderEventType.DEVOLVIDO),
            detail.events.map { it.type },
        )
        assertEquals("Luis Almeida", detail.events.first().actorName)
        assertTrue(Regex("PED-\\d{4}").matches(detail.code))
        assertEquals(DeliveryStatus.NORMAL, detail.delivery)
    }

    @Test
    fun porLevantarECanceladoNaoEntramNoHistoricoEAListaActualizaSozinha() = runBlocking {
        val ana = register("ana@isptec.co.ao")
        auth.login("ana@isptec.co.ao", "Segura123")
        awaitOrders { it.size == 3 }
        val technicianId = db.userDao().firstIdByRole(ProfileRole.TECNICO)!!
        fun order(pickedUpAt: Long?, cancelledAt: Long? = null) = OrderEntity(
            requesterId = ana.id, technicianId = technicianId, registeredAt = 1, dueAt = 2,
            pickedUpAt = pickedUpAt, cancelledAt = cancelledAt, location = "DTI",
        )
        db.orderDao().create(order(pickedUpAt = null), emptyList(), emptyList())
        db.orderDao().create(order(pickedUpAt = null, cancelledAt = 1), emptyList(), emptyList())
        val visible = db.orderDao().create(order(pickedUpAt = 1), emptyList(), emptyList())
        val updated = awaitOrders { it.size > 3 }
        assertEquals(4, updated.size)
        assertNotNull(updated.single { it.id == visible.toString() })
    }

    @Test
    fun falhaAMeioDesfazOPedidoInteiro() {
        runBlocking {
            val technicianId = loginTechnician().id
            val order = OrderEntity(
                requesterId = technicianId, technicianId = technicianId,
                registeredAt = 1, dueAt = 2, pickedUpAt = 1, location = "DTI",
            )
            val event = OrderEventEntity(orderId = 0, type = OrderEventType.REGISTADO, actorId = technicianId, at = 1)
            assertThrows(SQLiteConstraintException::class.java) {
                runBlocking { db.orderDao().create(order, equipmentIds = listOf(9_999), events = listOf(event)) }
            }
            assertTrue(db.orderDao().observeAll().first().isEmpty())
        }
    }
}

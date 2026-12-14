package ao.co.isptec.aplm.geskitinfo.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class GesKitDbHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    init { setWriteAheadLoggingEnabled(true) }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        SCHEMA_V1.forEach { db.execSQL(it) }
        seedReferenceData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Quando a BD crescer, acrescenta aqui sem apagar dados:
        // if (oldVersion < 2) db.execSQL("CREATE TABLE locations (...)")
        // if (oldVersion < 3) db.execSQL("ALTER TABLE orders ADD COLUMN ...")
    }
    private fun seedReferenceData(db: SQLiteDatabase) {
        val salt = PasswordHasher.newSalt()
        db.insert("users", null, ContentValues().apply {
            put("email", "luis.almeida@isptec.co.ao")
            put("name", "Luis Almeida")
            put("department", "Departamento de Tecnologias de Informação")
            put("role", "TECNICO")
            put("password_salt", salt)
            put("password_hash", PasswordHasher.hash("Tecnico123", salt))
            put("created_at", System.currentTimeMillis())
        })
        listOf(
            Triple("EQ-0482", "Portátil Dell Latitude 5420", "PORTATIL"),
            Triple("EQ-0519", "Cabo HDMI 2 m", "CABO"),
            Triple("EQ-0604", "Adaptador USB-C multiportas", "ADAPTADOR"),
            Triple("EQ-0311", "Projector Epson EB-X51", "PROJECTOR"),
            Triple("EQ-0745", "Extensão eléctrica 5 m", "EXTENSAO"),
            Triple("EQ-0812", "Portátil Lenovo ThinkPad L14", "PORTATIL"),
        ).forEach { (code, name, type) ->
            db.insert("equipment", null, ContentValues().apply {
                put("code", code); put("name", name); put("type", type)
            })
        }
    }

    companion object {
        const val DB_NAME = "geskitinfo.db"
        const val DB_VERSION = 1

        private val SCHEMA_V1 = listOf(
            """CREATE TABLE users (
                id            INTEGER PRIMARY KEY AUTOINCREMENT,
                email         TEXT    NOT NULL UNIQUE COLLATE NOCASE,
                name          TEXT    NOT NULL,
                department    TEXT    NOT NULL,
                role          TEXT    NOT NULL,
                password_hash TEXT    NOT NULL,
                password_salt TEXT    NOT NULL,
                created_at    INTEGER NOT NULL
            )""",
            """CREATE TABLE equipment (
                id            INTEGER PRIMARY KEY AUTOINCREMENT,
                code          TEXT NOT NULL UNIQUE,
                name          TEXT NOT NULL,
                type          TEXT NOT NULL,
                brand_model   TEXT,
                serial_number TEXT,
                status        TEXT NOT NULL DEFAULT 'DISPONIVEL'
            )""",
            """CREATE TABLE orders (
                id            INTEGER PRIMARY KEY AUTOINCREMENT,
                code          TEXT    NOT NULL UNIQUE,
                requester_id  INTEGER NOT NULL REFERENCES users(id),
                technician_id INTEGER NOT NULL REFERENCES users(id),
                status        TEXT    NOT NULL,
                registered_at INTEGER NOT NULL,
                due_at        INTEGER NOT NULL,
                location      TEXT    NOT NULL,
                care_note     TEXT
            )""",
            """CREATE TABLE order_items (
                order_id     INTEGER NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
                equipment_id INTEGER NOT NULL REFERENCES equipment(id),
                PRIMARY KEY (order_id, equipment_id)
            )""",
            """CREATE TABLE order_events (
                id        INTEGER PRIMARY KEY AUTOINCREMENT,
                order_id  INTEGER NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
                type      TEXT    NOT NULL,
                actor_id  INTEGER REFERENCES users(id),
                target_id INTEGER REFERENCES users(id),
                at        INTEGER NOT NULL
            )""",
            "CREATE INDEX idx_orders_requester ON orders(requester_id, registered_at DESC)",
            "CREATE INDEX idx_events_order ON order_events(order_id, at)",
        )
    }
}
package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "materiales")
data class MaterialEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String,
    val unidad: String,
    val costoUnitario: Double,
    val cantidadDisponible: Double,
    val imagenPath: String = "",
    val stockMinimo: Double = 2.0
)

@Entity(tableName = "productos")
data class ProductoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String,
    val genero: String,
    val precioVenta: Double,
    val imagenPath: String = ""
)

@Entity(
    tableName = "recetas",
    foreignKeys = [
        ForeignKey(
            entity = ProductoEntity::class,
            parentColumns = ["id"],
            childColumns = ["productoId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MaterialEntity::class,
            parentColumns = ["id"],
            childColumns = ["materialId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("productoId"), Index("materialId")]
)
data class RecetaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productoId: Int,
    val materialId: Int,
    val cantidadUsada: Double
)

@Entity(tableName = "pedidos")
data class PedidoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val numeroPedido: Int,
    val clienteNombre: String,
    val clienteTelefono: String,
    val notas: String = "",
    val pedidoListo: Boolean = false,
    val pagoRecibido: Boolean = false,
    val montoAbonado: Double = 0.0,
    val concretado: Boolean = false,
    val totalVenta: Double,
    val totalCostoMateriales: Double,
    val gananciaNeta: Double,
    val fechaCreacionMillis: Long = System.currentTimeMillis(),
    val fechaConcretadoMillis: Long? = null,
    val fechaEntregaMillis: Long? = null,
    val etapaProduccion: String = "en_espera",
    val metodoEntrega: String = "retiro",
    val direccionEntrega: String = "",
    val comprobantePath: String = ""
)

@Entity(
    tableName = "pedido_items",
    foreignKeys = [
        ForeignKey(
            entity = PedidoEntity::class,
            parentColumns = ["id"],
            childColumns = ["pedidoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("pedidoId")]
)
data class PedidoItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val pedidoId: Int,
    val productoId: Int,
    val nombreProducto: String,
    val cantidad: Int,
    val precioUnitario: Double,
    val costoMaterialUnitario: Double,
    val variante: String = ""
)

@Entity(tableName = "gastos")
data class GastoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val concepto: String,
    val categoria: String,
    val monto: Double,
    val fechaMillis: Long = System.currentTimeMillis()
)

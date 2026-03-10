package com.example.ipcalculator

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

data class IPEntry(
    val label: String,
    val ip: String,
    val ipClass: String,
    val networkAddress: String
)

data class NetworkGroup(
    val network: String,
    val ipClass: String,
    val entries: MutableList<IPEntry> = mutableListOf()
)

data class MaskResult(
    val label: String,
    val ip: String,
    val ipClass: String,
    val bits: String,
    val ipBinary: String,
    val mask: String,
    val maskBinary: String,
    val networkAddr: String,
    val networkBinary: String,
    val broadcastAddr: String,
    val broadcastBinary: String
)

class MainActivity : AppCompatActivity() {

    private val ipList = mutableListOf<IPEntry>()
    private lateinit var ipAdapter: IPListAdapter
    private lateinit var groupAdapter: GroupAdapter
    private lateinit var maskAdapter: MaskAdapter
    private val labels = listOf("a","b","c","d","e","f","g","h","i","j","k","l","m","n","o","p")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val etIp      = findViewById<EditText>(R.id.etIpAddress)
        val btnAdd    = findViewById<Button>(R.id.btnAdd)
        val btnGroup  = findViewById<Button>(R.id.btnGroup)
        val btnClear  = findViewById<Button>(R.id.btnClear)
        val btnMask   = findViewById<Button>(R.id.btnMask)
        val rvIps     = findViewById<RecyclerView>(R.id.rvIpList)
        val rvGroups  = findViewById<RecyclerView>(R.id.rvGroups)
        val rvMasks   = findViewById<RecyclerView>(R.id.rvMasks)
        val tvError   = findViewById<TextView>(R.id.tvError)
        val tvIpCount = findViewById<TextView>(R.id.tvIpCount)

        ipAdapter   = IPListAdapter(ipList) { position ->
            ipList.removeAt(position)
            updateLabels()
            ipAdapter.notifyDataSetChanged()
            tvIpCount.text = "IPs agregadas: ${ipList.size}"
            rvGroups.adapter = GroupAdapter(emptyList())
            rvMasks.adapter  = MaskAdapter(emptyList())
        }
        groupAdapter = GroupAdapter(emptyList())
        maskAdapter  = MaskAdapter(emptyList())

        rvIps.layoutManager    = LinearLayoutManager(this)
        rvIps.adapter          = ipAdapter
        rvIps.isNestedScrollingEnabled = true

        rvGroups.layoutManager = LinearLayoutManager(this)
        rvGroups.adapter       = groupAdapter
        rvGroups.isNestedScrollingEnabled = false

        rvMasks.layoutManager  = LinearLayoutManager(this)
        rvMasks.adapter        = maskAdapter
        rvMasks.isNestedScrollingEnabled = false

        // ── AGREGAR IP ──────────────────────────────────────────────────────
        btnAdd.setOnClickListener {
            val ipText = etIp.text.toString().trim()
            tvError.visibility = View.GONE

            if (ipText.isEmpty()) {
                tvError.text = "Ingrese una direccion IP"
                tvError.visibility = View.VISIBLE
                return@setOnClickListener
            }

            val result = classifyIP(ipText)
            if (result == null) {
                tvError.text = "IP invalida. Formato: xxx.xxx.xxx.xxx"
                tvError.visibility = View.VISIBLE
                return@setOnClickListener
            }

            val label = if (ipList.size < labels.size) labels[ipList.size] else "(${ipList.size + 1})"
            ipList.add(IPEntry(label, ipText, result.first, result.second))
            ipAdapter.notifyItemInserted(ipList.size - 1)
            tvIpCount.text = "IPs agregadas: ${ipList.size}"
            etIp.setText("")
            rvGroups.adapter = GroupAdapter(emptyList())
            rvMasks.adapter  = MaskAdapter(emptyList())
        }

        // ── AGRUPAR REDES ───────────────────────────────────────────────────
        btnGroup.setOnClickListener {
            if (ipList.isEmpty()) {
                tvError.text = "Agregue al menos una IP"
                tvError.visibility = View.VISIBLE
                return@setOnClickListener
            }
            tvError.visibility = View.GONE
            groupAdapter = GroupAdapter(groupByNetwork(ipList))
            rvGroups.adapter = groupAdapter
        }

        // ── MASCARA Y DIFUSION ──────────────────────────────────────────────
        btnMask.setOnClickListener {
            if (ipList.isEmpty()) {
                tvError.text = "Agregue al menos una IP"
                tvError.visibility = View.VISIBLE
                return@setOnClickListener
            }
            tvError.visibility = View.GONE
            val results = ipList.map { calcMask(it) }
            maskAdapter = MaskAdapter(results)
            rvMasks.adapter = maskAdapter
        }

        // ── LIMPIAR ─────────────────────────────────────────────────────────
        btnClear.setOnClickListener {
            ipList.clear()
            ipAdapter.notifyDataSetChanged()
            rvGroups.adapter = GroupAdapter(emptyList())
            rvMasks.adapter  = MaskAdapter(emptyList())
            tvIpCount.text = "IPs agregadas: 0"
            tvError.visibility = View.GONE
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private fun updateLabels() {
        for (i in ipList.indices) {
            val label = if (i < labels.size) labels[i] else "(${i + 1})"
            ipList[i] = ipList[i].copy(label = label)
        }
    }

    private fun classifyIP(ip: String): Pair<String, String>? {
        val parts = ip.split(".")
        if (parts.size != 4) return null
        val octets = try { parts.map { it.toInt() } }
        catch (e: NumberFormatException) { return null }
        if (octets.any { it < 0 || it > 255 }) return null

        val first = octets[0]
        return when {
            first in 1..126   -> Pair("A", "${octets[0]}.0.0.0")
            first in 128..191 -> Pair("B", "${octets[0]}.${octets[1]}.0.0")
            first in 192..223 -> Pair("C", "${octets[0]}.${octets[1]}.${octets[2]}.0")
            else -> null
        }
    }

    private fun groupByNetwork(entries: List<IPEntry>): List<NetworkGroup> {
        val map = linkedMapOf<String, NetworkGroup>()
        for (entry in entries) {
            val key = entry.networkAddress
            if (!map.containsKey(key)) map[key] = NetworkGroup(key, entry.ipClass)
            map[key]!!.entries.add(entry)
        }
        return map.values.toList()
    }

    private fun calcMask(entry: IPEntry): MaskResult {
        val octets = entry.ip.split(".").map { it.toInt() }

        // Mascara según clase
        val maskOctets = when (entry.ipClass) {
            "A"  -> listOf(255, 0,   0,   0  )
            "B"  -> listOf(255, 255, 0,   0  )
            else -> listOf(255, 255, 255, 0  )  // C
        }
        val bits = when (entry.ipClass) { "A" -> "/8"; "B" -> "/16"; else -> "/24" }

        // AND para dirección de red
        val networkOctets   = octets.zip(maskOctets).map { (ip, m) -> ip and m }

        // Difusión: porción de host toda en 1s
        val invertedMask    = maskOctets.map { it xor 255 }
        val broadcastOctets = networkOctets.zip(invertedMask).map { (n, inv) -> n or inv }

        fun toBin(o: List<Int>) = o.joinToString(".") {
            it.toString(2).padStart(8, '0')
        }
        fun toIp(o: List<Int>) = o.joinToString(".")

        return MaskResult(
            label          = entry.label,
            ip             = entry.ip,
            ipClass        = entry.ipClass,
            bits           = bits,
            ipBinary       = toBin(octets),
            mask           = toIp(maskOctets),
            maskBinary     = toBin(maskOctets),
            networkAddr    = toIp(networkOctets),
            networkBinary  = toBin(networkOctets),
            broadcastAddr  = toIp(broadcastOctets),
            broadcastBinary= toBin(broadcastOctets)
        )
    }
}

// ─── Adapter: lista de IPs ingresadas ────────────────────────────────────────
class IPListAdapter(
    private val items: MutableList<IPEntry>,
    private val onDelete: (Int) -> Unit
) : RecyclerView.Adapter<IPListAdapter.VH>() {

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvLabel  : TextView    = view.findViewById(R.id.tvLabel)
        val tvIp     : TextView    = view.findViewById(R.id.tvIp)
        val tvClass  : TextView    = view.findViewById(R.id.tvClass)
        val tvNetwork: TextView    = view.findViewById(R.id.tvNetwork)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_ip, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.tvLabel.text   = item.label.uppercase()
        holder.tvIp.text      = item.ip
        holder.tvClass.text   = "Clase ${item.ipClass}"
        holder.tvNetwork.text = "Red: ${item.networkAddress}"
        holder.btnDelete.setOnClickListener { onDelete(holder.adapterPosition) }
    }

    override fun getItemCount() = items.size
}

// ─── Adapter: grupos por red ──────────────────────────────────────────────────
class GroupAdapter(private val groups: List<NetworkGroup>) :
    RecyclerView.Adapter<GroupAdapter.VH>() {

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvGroupNetwork: TextView = view.findViewById(R.id.tvGroupNetwork)
        val tvGroupClass  : TextView = view.findViewById(R.id.tvGroupClass)
        val tvGroupMembers: TextView = view.findViewById(R.id.tvGroupMembers)
        val tvGroupIPs    : TextView = view.findViewById(R.id.tvGroupIPs)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_group, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val g = groups[position]

        holder.tvGroupNetwork.text = g.network
        holder.tvGroupClass.text   = "Clase ${g.ipClass}"

        val labelsList = g.entries.map { "\"${it.label}\"" }
        val labelsText = when (labelsList.size) {
            1    -> labelsList[0]
            2    -> "${labelsList[0]} y ${labelsList[1]}"
            else -> labelsList.dropLast(1).joinToString(" ") + " y ${labelsList.last()}"
        }

        val redORedes = if (g.entries.size == 1) "red" else "redes"
        holder.tvGroupMembers.text =
            "La red ${g.network} tiene como $redORedes a $labelsText"
        holder.tvGroupIPs.text =
            g.entries.joinToString("\n") { "  ${it.label}) ${it.ip}" }
    }

    override fun getItemCount() = groups.size
}

// ─── Adapter: mascara y difusion ─────────────────────────────────────────────
class MaskAdapter(private val items: List<MaskResult>) :
    RecyclerView.Adapter<MaskAdapter.VH>() {

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvMaskLabel    : TextView = view.findViewById(R.id.tvMaskLabel)
        val tvMaskContent  : TextView = view.findViewById(R.id.tvMaskContent)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_mask, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val r = items[position]
        holder.tvMaskLabel.text = "${r.label.uppercase()})  ${r.ip}  —  Clase ${r.ipClass} ${r.bits}"

        holder.tvMaskContent.text = """
IP        : ${r.ip}
Binario   : ${r.ipBinary}

Mascara   : ${r.mask}
Binario   : ${r.maskBinary}

Red (AND) : ${r.networkAddr}
Binario   : ${r.networkBinary}

Difusion  : ${r.broadcastAddr}
Binario   : ${r.broadcastBinary}
        """.trimIndent()
    }

    override fun getItemCount() = items.size
}
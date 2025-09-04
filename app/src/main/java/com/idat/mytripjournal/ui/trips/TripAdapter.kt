package com.idat.mytripjournal.ui.trips

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.idat.mytripjournal.data.model.Trip
import com.idat.mytripjournal.databinding.ItemTripBinding

class TripAdapter(
    private val onEdit: (Trip) -> Unit,
    private val onDelete: (Trip) -> Unit,
    private val onMap: (Trip) -> Unit     // NUEVO
) : ListAdapter<Trip, TripAdapter.VH>(DIFF) {

    inner class VH(val b: ItemTripBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, v: Int): VH =
        VH(ItemTripBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, pos: Int) {
        val t = getItem(pos)

        // Datos
        h.b.tvTitle.text = t.title
        h.b.tvCity.text  = t.city
        h.b.tvDesc?.let {
            it.text = t.description
            it.visibility = if (t.description.isBlank()) View.GONE else View.VISIBLE
        }

        // Imagen
        if (t.imageUrl.isBlank()) {
            h.b.iv.setImageResource(android.R.color.darker_gray)
        } else {
            Glide.with(h.b.iv).load(t.imageUrl).centerCrop().into(h.b.iv)
        }

        // Ocultar botones antiguos (si existen en el layout)
        h.b.btnEdit?.visibility = View.GONE
        h.b.btnDelete?.visibility = View.GONE

        // Long-press: Editar / Eliminar / Ver en mapa
        h.b.root.setOnLongClickListener { v ->
            val ctx = v.context
            val opciones = arrayOf("Editar", "Eliminar", "Ver en mapa")
            AlertDialog.Builder(ctx)
                .setTitle(t.title.ifBlank { "Acciones" })
                .setItems(opciones) { _, which ->
                    when (which) {
                        0 -> onEdit(t)
                        1 -> AlertDialog.Builder(ctx)
                            .setMessage("¿Eliminar \"${t.title}\"?")
                            .setPositiveButton("Eliminar") { _, _ -> onDelete(t) }
                            .setNegativeButton("Cancelar", null)
                            .show()
                        2 -> onMap(t)
                    }
                }
                .show()
            true
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Trip>() {
            override fun areItemsTheSame(o: Trip, n: Trip) = o.id == n.id
            override fun areContentsTheSame(o: Trip, n: Trip) = o == n
        }
    }
}

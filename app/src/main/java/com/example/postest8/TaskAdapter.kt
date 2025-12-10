package com.example.postest8

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.postest8.databinding.ItemTaskBinding
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.database.DatabaseReference

class TaskAdapter(
    private val tasks: List<Task>,
    private val tasksRef: DatabaseReference,
    private val context: MainActivity,
    private val onTaskUpdated: () -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        const val TYPE_HEADER = 0
        const val TYPE_TASK = 1
    }

    private val items = mutableListOf<Any>()

    init {
        buildItemsList()
    }

    private fun buildItemsList() {
        items.clear()

        val incompleteTasks = tasks.filter { !it.isCompleted }
        val completedTasks = tasks.filter { it.isCompleted }

        if (incompleteTasks.isNotEmpty()) {
            items.add("HARI INI")
            items.addAll(incompleteTasks)
        }

        if (completedTasks.isNotEmpty()) {
            items.add("SELESAI")
            items.addAll(completedTasks)
        }
    }

    override fun getItemViewType(position: Int): Int {
        return if (items[position] is String) TYPE_HEADER else TYPE_TASK
    }

    inner class HeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvHeader: TextView = itemView.findViewById(android.R.id.text1)

        fun bind(header: String) {
            tvHeader.text = header
        }
    }

    inner class TaskViewHolder(private val binding: ItemTaskBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private var isBinding = false  // Flag untuk cek apakah sedang binding

        fun bind(task: Task) {
            isBinding = true  // Tandai sedang binding

            binding.tvTitle.text = task.title
            binding.tvDescription.text = task.description
            binding.tvDeadline.text = task.deadline

            // Hapus listener dulu
            binding.checkBoxTask.setOnCheckedChangeListener(null)

            // Set checked state
            binding.checkBoxTask.isChecked = task.isCompleted
            updateTaskAppearance(task.isCompleted)

            isBinding = false  // Selesai binding

            // Pasang listener baru
            binding.checkBoxTask.setOnCheckedChangeListener { _, isChecked ->
                // HANYA jalankan jika BUKAN sedang binding
                if (!isBinding) {
                    // Update tampilan
                    updateTaskAppearance(isChecked)

                    // Update ke Firebase
                    task.id?.let { taskId ->
                        tasksRef.child(taskId).child("completed").setValue(isChecked)
                            .addOnSuccessListener {
                                val message = if (isChecked) "Tugas Selesai! ✓" else "Tugas Belum Selesai"
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

                                // Trigger refresh
                                onTaskUpdated()
                            }
                            .addOnFailureListener { error ->
                                Toast.makeText(context, "Gagal update: ${error.message}", Toast.LENGTH_SHORT).show()
                            }
                    }
                }
            }

            binding.imageDelete.setOnClickListener {
                deleteTask(task, adapterPosition)
            }

            binding.root.setOnClickListener {
                val dialog = AddTaskDialog(context, tasksRef, task)
                dialog.show()
            }
        }

        private fun updateTaskAppearance(isCompleted: Boolean) {
            if (isCompleted) {
                binding.tvTitle.paintFlags = binding.tvTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                binding.tvDescription.paintFlags = binding.tvDescription.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG

                binding.tvTitle.alpha = 0.5f
                binding.tvDescription.alpha = 0.5f
                binding.tvDeadline.alpha = 0.5f

                binding.tvTitle.setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
                binding.taskItemLayout.backgroundTintList = ContextCompat.getColorStateList(context, android.R.color.white)
            } else {
                binding.tvTitle.paintFlags = binding.tvTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                binding.tvDescription.paintFlags = binding.tvDescription.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()

                binding.tvTitle.alpha = 1.0f
                binding.tvDescription.alpha = 0.8f
                binding.tvDeadline.alpha = 1.0f

                binding.tvTitle.setTextColor(ContextCompat.getColor(context, android.R.color.black))
            }
        }

        private fun deleteTask(task: Task, position: Int) {
            task.id?.let { taskId ->
                tasksRef.child(taskId).removeValue()
                    .addOnSuccessListener {
                        Snackbar.make(binding.root, "Tugas dihapus", Snackbar.LENGTH_LONG)
                            .setAction("Undo") {
                                tasksRef.child(taskId).setValue(task)
                                Toast.makeText(context, "Tugas dikembalikan", Toast.LENGTH_SHORT).show()
                            }
                            .show()
                    }
                    .addOnFailureListener { error ->
                        Toast.makeText(context, "Gagal hapus: ${error.message}", Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_HEADER) {
            val view = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_1, parent, false)

            val textView = view.findViewById<TextView>(android.R.id.text1)
            textView.setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
            textView.textSize = 12f
            textView.setPadding(48, 32, 16, 16)
            textView.setTypeface(null, android.graphics.Typeface.BOLD)

            HeaderViewHolder(view)
        } else {
            val binding = ItemTaskBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            TaskViewHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is HeaderViewHolder -> holder.bind(items[position] as String)
            is TaskViewHolder -> holder.bind(items[position] as Task)
        }
    }

    override fun getItemCount() = items.size
}
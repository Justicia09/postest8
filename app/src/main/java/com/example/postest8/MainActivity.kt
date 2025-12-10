package com.example.postest8

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.postest8.databinding.ActivityMainBinding
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class MainActivity : AppCompatActivity() {

    private lateinit var rvTasks: RecyclerView
    private lateinit var tasksRef : DatabaseReference
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        rvTasks = binding.rvTasks
        rvTasks.layoutManager = LinearLayoutManager(this)

        tasksRef = FirebaseDatabase.getInstance().getReference("tasks")

        fetchData()
        setupAddButton()
    }

    private fun fetchData() {
        tasksRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val tasks = mutableListOf<Task>()
                for (data in snapshot.children) {
                    val task = data.getValue(Task::class.java)?.apply {
                        id = data.key
                    }
                    task?.let { tasks.add(it) }
                }

                tasks.sortBy { it.isCompleted }

                if (tasks.isEmpty()) {
                    binding.emptyState.visibility = View.VISIBLE
                    binding.rvTasks.visibility = View.GONE
                } else {
                    binding.emptyState.visibility = View.GONE
                    binding.rvTasks.visibility = View.VISIBLE
                }

                // Callback kosong karena Firebase listener sudah otomatis refresh
                rvTasks.adapter = TaskAdapter(tasks, tasksRef, this@MainActivity) {}
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@MainActivity, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun setupAddButton() {
        binding.fabAddTask.setOnClickListener {
            val dialog = AddTaskDialog(this, tasksRef)
            dialog.show()
        }
    }
}
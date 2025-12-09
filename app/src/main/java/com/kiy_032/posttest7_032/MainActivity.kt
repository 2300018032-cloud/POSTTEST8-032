package com.kiy_032.posttest7_032

import android.app.DatePickerDialog
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.FirebaseApp
import com.google.firebase.database.*
import com.kiy_032.posttest7_032.databinding.ActivityMainBinding
import com.kiy_032.posttest7_032.databinding.DialogTaskBinding
import java.util.Calendar

class MainActivity : AppCompatActivity(), TaskAdapter.TaskListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: TaskAdapter
    private val tasks = mutableListOf<Task>()

    // Firebase
    private lateinit var dbRef: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Inisialisasi Firebase
        FirebaseApp.initializeApp(this)
        dbRef = FirebaseDatabase.getInstance().getReference("tasks")

        // Setup RecyclerView
        adapter = TaskAdapter(tasks, this)
        binding.rvTasks.layoutManager = LinearLayoutManager(this)
        binding.rvTasks.adapter = adapter

        // Load data dari Firebase (realtime listener)
        observeTasksFromFirebase()

        updateEmptyState()

        // FAB tambah tugas
        binding.fabAdd.setOnClickListener {
            showTaskDialog(isEdit = false, task = null)
        }
    }

    // =================== FIREBASE ======================

    private fun observeTasksFromFirebase() {
        dbRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                tasks.clear()
                for (child in snapshot.children) {
                    val task = child.getValue(Task::class.java)
                    if (task != null) {
                        tasks.add(task)
                    }
                }
                reorderTasks()
                updateEmptyState()
            }

            override fun onCancelled(error: DatabaseError) {
                Snackbar.make(
                    binding.root,
                    "Gagal memuat data: ${error.message}",
                    Snackbar.LENGTH_SHORT
                ).show()
            }
        })
    }

    // =================== UI HELPER =====================

    private fun updateEmptyState() {
        if (tasks.isEmpty()) {
            binding.emptyState.visibility = android.view.View.VISIBLE
            binding.rvTasks.visibility = android.view.View.GONE
        } else {
            binding.emptyState.visibility = android.view.View.GONE
            binding.rvTasks.visibility = android.view.View.VISIBLE
        }
    }

    /** Urutkan: belum selesai di atas, selesai di bawah */
    private fun reorderTasks() {
        tasks.sortWith(
            compareBy<Task> { it.isDone }               // false dulu, true di bawah
                .thenBy { it.title.lowercase() }        // urut judul
        )
        adapter.notifyDataSetChanged()
    }

    // =================== DIALOG TAMBAH / EDIT =====================

    private fun showTaskDialog(isEdit: Boolean, task: Task?) {
        val dialogBinding = DialogTaskBinding.inflate(layoutInflater)

        if (isEdit && task != null) {
            dialogBinding.tvDialogTitle.text = "Edit Tugas"
            dialogBinding.etTitle.setText(task.title)
            dialogBinding.etDescription.setText(task.description)
            dialogBinding.etDeadline.setText(task.deadline)
        } else {
            dialogBinding.tvDialogTitle.text = "Tambah Tugas Baru"
        }

        // Fungsi pembuka DatePicker
        val openDatePicker = {
            showDatePicker { dateString ->
                dialogBinding.etDeadline.setText(dateString)
            }
        }

        // Klik field deadline
        dialogBinding.etDeadline.setOnClickListener {
            openDatePicker()
        }

        // Klik ikon kalender di endIcon
        dialogBinding.tilDeadline.setEndIconOnClickListener {
            openDatePicker()
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnCancel.setOnClickListener { dialog.dismiss() }

        dialogBinding.btnSave.setOnClickListener {
            val title = dialogBinding.etTitle.text.toString().trim()
            val desc = dialogBinding.etDescription.text?.toString()?.trim()
            val deadline = dialogBinding.etDeadline.text.toString().trim()

            if (title.isEmpty() || deadline.isEmpty()) {
                Snackbar.make(
                    binding.root,
                    "Judul dan deadline wajib diisi",
                    Snackbar.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            if (isEdit && task != null) {
                // UPDATE ke Firebase
                val updatedTask = task.copy(
                    title = title,
                    description = desc,
                    deadline = deadline
                )
                dbRef.child(updatedTask.id.toString()).setValue(updatedTask)
                Snackbar.make(binding.root, "Tugas diperbarui", Snackbar.LENGTH_SHORT).show()
            } else {
                // ID sederhana: pakai timestamp
                val newId = System.currentTimeMillis()
                val newTask = Task(
                    id = newId,
                    title = title,
                    description = desc,
                    deadline = deadline,
                    isDone = false
                )
                dbRef.child(newId.toString()).setValue(newTask)
                Snackbar.make(binding.root, "Tugas ditambahkan", Snackbar.LENGTH_SHORT).show()
            }

            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showDatePicker(onSelected: (String) -> Unit) {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val day = cal.get(Calendar.DAY_OF_MONTH)

        val dialog = DatePickerDialog(this, { _, y, m, d ->
            // format: d/m/yyyy
            val dateStr = "$d/${m + 1}/$y"
            onSelected(dateStr)
        }, year, month, day)

        dialog.show()
    }

    // =================== LISTENER ADAPTER =====================

    override fun onTaskClicked(task: Task) {
        showTaskDialog(isEdit = true, task = task)
    }

    override fun onTaskDelete(task: Task) {
        // Hapus dari Firebase, listener akan refresh list
        dbRef.child(task.id.toString()).removeValue()
        Snackbar.make(binding.root, "Tugas dihapus", Snackbar.LENGTH_SHORT).show()
    }

    override fun onTaskChecked(task: Task, isChecked: Boolean) {
        // Update status selesai di Firebase
        task.isDone = isChecked
        dbRef.child(task.id.toString()).setValue(task)

        if (isChecked) {
            Snackbar.make(binding.root, "Tugas diperbarui", Snackbar.LENGTH_SHORT).show()
        }

        // Urutkan ulang di sisi lokal (listener juga akan kepanggil)
        reorderTasks()
    }
}

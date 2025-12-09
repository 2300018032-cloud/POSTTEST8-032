package com.kiy_032.posttest7_032

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import java.util.Calendar

class TaskAdapter(
    private val tasks: MutableList<Task>,
    private val listener: TaskListener
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    interface TaskListener {
        fun onTaskClicked(task: Task)
        fun onTaskDelete(task: Task)
        fun onTaskChecked(task: Task, isChecked: Boolean)
    }

    inner class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val cbDone: CheckBox = itemView.findViewById(R.id.cbDone)
        val tvTitle: TextView = itemView.findViewById(R.id.tvTaskTitle)
        val tvDesc: TextView = itemView.findViewById(R.id.tvTaskDesc)
        val tvDeadline: TextView = itemView.findViewById(R.id.tvDeadline)
        val btnDelete: ImageView = itemView.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun getItemCount(): Int = tasks.size

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = tasks[position]

        holder.tvTitle.text = task.title
        holder.tvDesc.text = task.description ?: ""
        holder.tvDeadline.text = task.deadline

        // cek deadline lewat atau belum
        val isDeadlineOver = isDeadlinePassed(task.deadline)

        // transparansi hanya kalau sudah selesai
        holder.itemView.alpha = if (task.isDone) 0.4f else 1f

        // coret judul kalau selesai ATAU deadline lewat
        if (task.isDone || isDeadlineOver) {
            holder.tvTitle.paintFlags =
                holder.tvTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        } else {
            holder.tvTitle.paintFlags =
                holder.tvTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
        }

        // style chip deadline
        val context = holder.itemView.context
        if (isDeadlineOver && !task.isDone) {
            // overdue tapi belum selesai → merah
            holder.tvDeadline.setTextColor(
                ContextCompat.getColor(context, android.R.color.holo_red_dark)
            )
            holder.tvDeadline.background =
                ContextCompat.getDrawable(context, R.drawable.bg_deadline_overdue_chip)
        } else {
            // normal
            holder.tvDeadline.setTextColor(
                ContextCompat.getColor(context, android.R.color.holo_blue_dark)
            )
            holder.tvDeadline.background =
                ContextCompat.getDrawable(context, R.drawable.bg_deadline_chip)
        }

        // penting: reset listener dulu
        holder.cbDone.setOnCheckedChangeListener(null)
        holder.cbDone.isChecked = task.isDone

        holder.cbDone.setOnCheckedChangeListener { _, isChecked ->
            listener.onTaskChecked(task, isChecked)
        }

        holder.itemView.setOnClickListener {
            listener.onTaskClicked(task)
        }

        holder.btnDelete.setOnClickListener {
            listener.onTaskDelete(task)
        }
    }

    /** helper: cek apakah deadline (format d/m/yyyy) sudah lewat hari ini */
    private fun isDeadlinePassed(deadline: String): Boolean {
        return try {
            val parts = deadline.split("/")
            val day = parts[0].toInt()
            val month = parts[1].toInt() - 1
            val year = parts[2].toInt()

            val deadlineCal = Calendar.getInstance()
            deadlineCal.set(year, month, day, 0, 0, 0)
            deadlineCal.set(Calendar.MILLISECOND, 0)

            val today = Calendar.getInstance()
            today.set(Calendar.HOUR_OF_DAY, 0)
            today.set(Calendar.MINUTE, 0)
            today.set(Calendar.SECOND, 0)
            today.set(Calendar.MILLISECOND, 0)

            deadlineCal.before(today)
        } catch (e: Exception) {
            false
        }
    }
}
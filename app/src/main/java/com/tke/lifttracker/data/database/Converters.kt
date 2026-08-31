package com.tke.lifttracker.data.database

import androidx.room.TypeConverter
import com.tke.lifttracker.data.entity.JobStatus

class Converters {
    @TypeConverter fun jobStatusToString(s: JobStatus): String = s.name
    @TypeConverter fun stringToJobStatus(s: String): JobStatus =
        runCatching { JobStatus.valueOf(s) }.getOrDefault(JobStatus.Active)
}

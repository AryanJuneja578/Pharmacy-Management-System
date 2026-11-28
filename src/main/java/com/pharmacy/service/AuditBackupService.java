package com.pharmacy.service;

import com.pharmacy.model.BaseEntity;
import com.pharmacy.util.AppLogger;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Logger;

/**
 * Service demonstrating Object Serialization and Deserialization as taught in Unit 3 and Lab 9 of UCS553.
 * Serializes operational snapshots and audit records to binary files using ObjectOutputStream.
 */
public class AuditBackupService {
    private static final Logger logger = AppLogger.getLogger(AuditBackupService.class);
    private final File backupDir;

    public AuditBackupService() {
        this(new File("backups"));
    }

    public AuditBackupService(File backupDir) {
        this.backupDir = backupDir;
        if (!this.backupDir.exists()) {
            this.backupDir.mkdirs();
        }
    }

    public static class BackupSnapshot implements Serializable {
        private static final long serialVersionUID = 1L;
        private final LocalDateTime timestamp;
        private final String backupType;
        private final List<? extends BaseEntity> records;

        public BackupSnapshot(String backupType, List<? extends BaseEntity> records) {
            this.timestamp = LocalDateTime.now();
            this.backupType = backupType;
            this.records = records;
        }

        public LocalDateTime getTimestamp() { return timestamp; }
        public String getBackupType() { return backupType; }
        public List<? extends BaseEntity> getRecords() { return records; }
    }

    public File saveBackup(String backupType, List<? extends BaseEntity> records) throws IOException {
        String filename = "backup_" + backupType.toLowerCase().replaceAll("\\s+", "_") + ".ser";
        File file = new File(backupDir, filename);

        BackupSnapshot snapshot = new BackupSnapshot(backupType, records);
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(file))) {
            oos.writeObject(snapshot);
            oos.flush();
        }

        logger.info("Serialized " + records.size() + " " + backupType + " records to " + file.getAbsolutePath());
        return file;
    }

    public BackupSnapshot readBackup(File file) throws IOException, ClassNotFoundException {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            BackupSnapshot snapshot = (BackupSnapshot) ois.readObject();
            logger.info("Deserialized backup of type " + snapshot.getBackupType() + " with " + snapshot.getRecords().size() + " records.");
            return snapshot;
        }
    }
}

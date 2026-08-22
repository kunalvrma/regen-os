// RegenOS Lifelog - Apps Script Sync Endpoint
// This script acts as the backend for the Lifelog feature.
// It implements a Last-Write-Wins (LWW) bidirectional sync.

function doPost(e) {
  try {
    const request = JSON.parse(e.postData.contents);
    const expectedToken = PropertiesService.getScriptProperties().getProperty("AUTH_TOKEN");
    
    if (expectedToken && request.authToken !== expectedToken) {
      return ContentService.createTextOutput(JSON.stringify({
        ok: false,
        error: "Unauthorized"
      })).setMimeType(ContentService.MimeType.JSON);
    }
    
    const deviceLastSync = request.deviceLastSync || 0;
    const now = new Date().getTime();
    
    const spreadsheet = SpreadsheetApp.getActiveSpreadsheet();
    let daysSheet = spreadsheet.getSheetByName("Days");
    let entriesSheet = spreadsheet.getSheetByName("Entries");
    
    // Initialize schema if missing
    if (!daysSheet) {
      daysSheet = spreadsheet.insertSheet("Days");
      daysSheet.appendRow(["day_id", "start_timestamp_iso", "end_timestamp_iso", "status", "ai_summary", "mirror_toast", "last_modified_iso", "deleted"]);
    }
    if (!entriesSheet) {
      entriesSheet = spreadsheet.insertSheet("Entries");
      entriesSheet.appendRow(["entry_id", "day_id", "timestamp_iso", "entry_type", "content", "last_modified_iso", "deleted"]);
    }
    
    const result = {
      serverDays: [],
      serverEntries: [],
      newSyncCheckpoint: now,
      ok: true
    };
    
    // 1. Process Days
    const serverDaysChanges = processDays(daysSheet, request.days, deviceLastSync);
    result.serverDays = serverDaysChanges;
    
    // 2. Process Entries
    const serverEntriesChanges = processEntries(entriesSheet, request.entries, deviceLastSync);
    result.serverEntries = serverEntriesChanges;
    
    return ContentService.createTextOutput(JSON.stringify(result)).setMimeType(ContentService.MimeType.JSON);
    
  } catch (error) {
    return ContentService.createTextOutput(JSON.stringify({
      ok: false,
      error: error.toString()
    })).setMimeType(ContentService.MimeType.JSON);
  }
}

function processDays(sheet, incomingDays, deviceLastSync) {
  const data = sheet.getDataRange().getValues();
  const headers = data[0];
  const rows = data.slice(1);
  
  // Build lookup map: day_id -> row index (0-indexed based on data array, so row + 1)
  const map = new Map();
  rows.forEach((row, index) => {
    map.set(row[0].toString(), index + 1);
  });
  
  const serverChanges = [];
  const incomingProcessed = new Set();
  
  // Apply incoming
  if (incomingDays && incomingDays.length > 0) {
    incomingDays.forEach(day => {
      incomingProcessed.add(day.dayId);
      const rowIndex = map.get(day.dayId);
      
      const newRowData = [
        day.dayId,
        day.startTimestamp,
        day.endTimestamp || "",
        day.status,
        day.aiSummaryJson || "",
        day.mirrorToast || "",
        day.lastModifiedAt,
        day.isDeleted ? "true" : "false"
      ];
      
      if (rowIndex !== undefined) {
        // Exists, LWW check
        const existingLastMod = rows[rowIndex - 1][6]; // last_modified_iso
        if (day.lastModifiedAt > existingLastMod) {
          sheet.getRange(rowIndex + 1, 1, 1, newRowData.length).setValues([newRowData]);
          rows[rowIndex - 1] = newRowData; // Update memory
        } else if (existingLastMod > deviceLastSync) {
          // Server won, add to changes to send back
          serverChanges.push(rowToDayObj(rows[rowIndex - 1]));
        }
      } else {
        // New row
        sheet.appendRow(newRowData);
      }
    });
  }
  
  // Find server changes not touched by incoming
  rows.forEach((row, index) => {
    const dayId = row[0].toString();
    const lastMod = row[6];
    if (!incomingProcessed.has(dayId) && lastMod > deviceLastSync) {
      serverChanges.push(rowToDayObj(row));
    }
  });
  
  return serverChanges;
}

function processEntries(sheet, incomingEntries, deviceLastSync) {
  const data = sheet.getDataRange().getValues();
  const headers = data[0];
  const rows = data.slice(1);
  
  const map = new Map();
  rows.forEach((row, index) => {
    map.set(row[0].toString(), index + 1);
  });
  
  const serverChanges = [];
  const incomingProcessed = new Set();
  
  if (incomingEntries && incomingEntries.length > 0) {
    incomingEntries.forEach(entry => {
      incomingProcessed.add(entry.entryId);
      const rowIndex = map.get(entry.entryId);
      
      const newRowData = [
        entry.entryId,
        entry.dayId || "",
        entry.timestamp,
        entry.entryType,
        entry.content || "",
        entry.lastModifiedAt,
        entry.isDeleted ? "true" : "false"
      ];
      
      if (rowIndex !== undefined) {
        const existingLastMod = rows[rowIndex - 1][5];
        if (entry.lastModifiedAt > existingLastMod) {
          sheet.getRange(rowIndex + 1, 1, 1, newRowData.length).setValues([newRowData]);
          rows[rowIndex - 1] = newRowData;
        } else if (existingLastMod > deviceLastSync) {
          serverChanges.push(rowToEntryObj(rows[rowIndex - 1]));
        }
      } else {
        sheet.appendRow(newRowData);
      }
    });
  }
  
  rows.forEach((row, index) => {
    const entryId = row[0].toString();
    const lastMod = row[5];
    if (!incomingProcessed.has(entryId) && lastMod > deviceLastSync) {
      serverChanges.push(rowToEntryObj(row));
    }
  });
  
  return serverChanges;
}

function rowToDayObj(row) {
  return {
    dayId: row[0].toString(),
    startTimestamp: Number(row[1]) || 0,
    endTimestamp: row[2] ? Number(row[2]) : null,
    status: row[3].toString(),
    aiSummaryJson: row[4] ? row[4].toString() : null,
    mirrorToast: row[5] ? row[5].toString() : null,
    lastModifiedAt: Number(row[6]) || 0,
    isDeleted: row[7].toString() === 'true'
  };
}

function rowToEntryObj(row) {
  return {
    entryId: row[0].toString(),
    dayId: row[1] ? row[1].toString() : null,
    timestamp: Number(row[2]) || 0,
    entryType: row[3].toString(),
    content: row[4].toString(),
    lastModifiedAt: Number(row[5]) || 0,
    isDeleted: row[6].toString() === 'true'
  };
}

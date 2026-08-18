// Lifelog Apps Script Backend
// Deploy as web app, get URL and put in Android settings

var CONFIG = {
  version: 'v1.0',
  sheetName: 'Lifelog',
  columns: [
    'ID', 'Timestamp', 'Date', 'Time', 'Hour',        // A-E
    'Activity', 'Mood', 'Energy',                     // F-H
    'Category', 'Context',                            // I-J (inferred)
    'Weekday', 'Week', 'Month'                        // K-M
  ]
};

function doGet(e) {
  return handleRequest(e.parameter);
}

function doPost(e) {
  var payload;
  try {
    payload = JSON.parse(e.postData.contents);
  } catch (err) {
    return jsonError('Invalid JSON payload');
  }
  return handleRequest(payload);
}

function handleRequest(req) {
  var action = req.action;
  var data = req.data || {};

  switch (action) {
    case 'logEntry':
      return logEntry(data);
    case 'getEntries':
      return getEntries(data.startDate, data.endDate);
    case 'getInferences':
      return getInferences(data.month);
    case 'getConfig':
      return jsonOk({ config: CONFIG });
    default:
      return jsonError('Unknown action: ' + action);
  }
}

// Log a new entry
function logEntry(data) {
  if (!data.id || !data.timestamp || !data.activity) {
    return jsonError('Missing required fields: id, timestamp, activity');
  }

  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = getOrCreateSheet(ss, CONFIG.sheetName);

  // Check for duplicate
  var existing = findEntryById(sheet, data.id);
  if (existing) {
    return jsonOk({ ok: true, duplicate: true });
  }

  // Parse timestamp
  var timestamp = new Date(data.timestamp);
  var date = Utilities.formatDate(timestamp, Session.getScriptTimeZone(), 'yyyy-MM-dd');
  var time = Utilities.formatDate(timestamp, Session.getScriptTimeZone(), 'HH:mm');
  var hour = timestamp.getHours();
  var weekday = ['sunday', 'monday', 'tuesday', 'wednesday', 'thursday', 'friday', 'saturday'][timestamp.getDay()];

  // Calculate week number
  var week = getWeekNumber(timestamp);
  var month = Utilities.formatDate(timestamp, Session.getScriptTimeZone(), 'yyyy-MM');

  // Infer category if not provided
  var category = data.category || inferCategory(data.activity);
  var context = data.context || inferContext(timestamp, data.activity);

  // Lock for concurrency
  var lock = LockService.getScriptLock();
  lock.waitLock(5000);

  try {
    sheet.appendRow([
      data.id,
      timestamp,
      date,
      time,
      hour,
      data.activity,
      data.mood || '',
      data.energy || '',
      category,
      context,
      weekday,
      week,
      month
    ]);

    return jsonOk({ ok: true, id: data.id });
  } finally {
    lock.releaseLock();
  }
}

// Get entries in a date range
function getEntries(startDate, endDate) {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = ss.getSheetByName(CONFIG.sheetName);

  if (!sheet) {
    return jsonOk({ entries: [] });
  }

  var data = sheet.getDataRange().getValues();
  if (data.length <= 1) {
    return jsonOk({ entries: [] });
  }

  var headers = data[0];
  var entries = [];

  for (var i = 1; i < data.length; i++) {
    var row = data[i];
    var date = row[2]; // Date column

    if (startDate && date < startDate) continue;
    if (endDate && date > endDate) continue;

    entries.push({
      id: row[0],
      timestamp: row[1] ? new Date(row[1]).toISOString() : null,
      date: row[2],
      time: row[3],
      activity: row[5],
      mood: row[6] || null,
      energy: row[7] || null,
      category: row[8] || null,
      context: row[9] || null,
      weekday: row[10],
      week: row[11],
      month: row[12]
    });
  }

  return jsonOk({ entries: entries });
}

// Get inferences for a month
function getInferences(month) {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = ss.getSheetByName(CONFIG.sheetName);

  if (!sheet) {
    return jsonOk({ inferences: {} });
  }

  var data = sheet.getDataRange().getValues();
  if (data.length <= 1) {
    return jsonOk({ inferences: {} });
  }

  var entries = [];
  for (var i = 1; i < data.length; i++) {
    var row = data[i];
    if (row[12] === month) { // Month column
      entries.push({
        category: row[8],
        hour: row[4],
        mood: row[6],
        energy: row[7]
      });
    }
  }

  // Calculate aggregates
  var categoryCounts = {};
  var hourlyEnergy = {};
  var moodCounts = {};

  entries.forEach(function(e) {
    if (e.category) {
      categoryCounts[e.category] = (categoryCounts[e.category] || 0) + 1;
    }
    if (e.hour !== null && e.energy) {
      if (!hourlyEnergy[e.hour]) hourlyEnergy[e.hour] = [];
      hourlyEnergy[e.hour].push(e.energy);
    }
    if (e.mood) {
      moodCounts[e.mood] = (moodCounts[e.mood] || 0) + 1;
    }
  });

  return jsonOk({
    inferences: {
      month: month,
      totalEntries: entries.length,
      categoryBreakdown: categoryCounts,
      moodBreakdown: moodCounts,
      hourlyEnergy: hourlyEnergy
    }
  });
}

// Helper: Find entry by ID
function findEntryById(sheet, id) {
  var data = sheet.getDataRange().getValues();
  for (var i = 1; i < data.length; i++) {
    if (data[i][0] === id) {
      return data[i];
    }
  }
  return null;
}

// Helper: Get or create sheet
function getOrCreateSheet(ss, name) {
  var sheet = ss.getSheetByName(name);
  if (!sheet) {
    sheet = ss.insertSheet(name);
    sheet.appendRow(CONFIG.columns);
    sheet.setFrozenRows(1);
  }
  return sheet;
}

// Helper: Infer category from activity text
function inferCategory(activity) {
  var lower = activity.toLowerCase();

  if (/\b(code|debug|ship|deploy|pr|review|frontend|backend|work|meeting|email)\b/.test(lower)) {
    return 'work';
  }
  if (/\b(gym|workout|exercise|ran|run|walk|yoga|lifted|swim)\b/.test(lower)) {
    return 'movement';
  }
  if (/\b(call|text|argued|mom|dad|friend|shruti|rahul|family|social)\b/.test(lower)) {
    return 'social';
  }
  if (/\b(ate|dinner|lunch|breakfast|cooked|coffee|tea|meal)\b/.test(lower)) {
    return 'nourish';
  }
  if (/\b(doomscroll|twitter|reddit|youtube|instagram|netflix|watched|scroll)\b/.test(lower)) {
    return 'drift';
  }
  if (/\b(slept|nap|woke|rest|relax|sleep)\b/.test(lower)) {
    return 'rest';
  }

  return 'general';
}

// Helper: Infer context from time and activity
function inferContext(timestamp, activity) {
  var hour = timestamp.getHours();
  var lower = activity.toLowerCase();

  // Explicit mentions
  if (/\b(office|work|desk)\b/.test(lower)) return 'office';
  if (/\b(commute|transit|train|bus|car)\b/.test(lower)) return 'transit';
  if (/\b(home|house|bed)\b/.test(lower)) return 'home';

  // Night shift pattern (9pm - 3am)
  if (hour >= 21 || hour <= 3) {
    if (/\b(code|work|debug)\b/.test(lower)) {
      return 'home'; // Night work = home
    }
  }

  // Default inference
  return 'home';
}

// Helper: Get week number
function getWeekNumber(date) {
  var d = new Date(Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()));
  var dayNum = d.getUTCDay() || 7;
  d.setUTCDate(d.getUTCDate() + 4 - dayNum);
  var yearStart = new Date(Date.UTC(d.getUTCFullYear(), 0, 1));
  return Math.ceil((((d - yearStart) / 86400000) + 1) / 7);
}

// Helper: JSON responses
function jsonOk(data) {
  return ContentService
    .createTextOutput(JSON.stringify({ ok: true, data: data }))
    .setMimeType(ContentService.MimeType.JSON);
}

function jsonError(message) {
  return ContentService
    .createTextOutput(JSON.stringify({ ok: false, error: message }))
    .setMimeType(ContentService.MimeType.JSON);
}

// Setup function for initial sheet creation
function setup() {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  getOrCreateSheet(ss, CONFIG.sheetName);
  Logger.log('Lifelog sheet created with columns: ' + CONFIG.columns.join(', '));
}

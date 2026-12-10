"""Reference implementation for local routine occurrence semantics (not Android UI)."""
import sqlite3
from datetime import datetime, date

SCHEMA = """
CREATE TABLE IF NOT EXISTS occurrence (
 id INTEGER PRIMARY KEY, day TEXT NOT NULL, scheduled TEXT NOT NULL,
 title TEXT NOT NULL, category TEXT NOT NULL,
 status TEXT NOT NULL DEFAULT 'PENDING' CHECK(status IN ('PENDING','DONE','NOT_DONE')),
 completed_at TEXT, recorded_at TEXT
);
CREATE TABLE IF NOT EXISTS status_history (
 id INTEGER PRIMARY KEY, occurrence_id INTEGER NOT NULL REFERENCES occurrence(id),
 status TEXT NOT NULL, recorded_at TEXT NOT NULL, completed_at TEXT
);
"""
def initialize(db):
    db.executescript(SCHEMA)
def mark(db, occurrence_id, status, now, completed_at=None):
    if status not in ('PENDING','DONE','NOT_DONE'): raise ValueError(status)
    if status == 'DONE': completed_at = completed_at or now
    else: completed_at = None
    with db:
        cursor = db.execute('UPDATE occurrence SET status=?, completed_at=?, recorded_at=? WHERE id=?',
                            (status, completed_at, now, occurrence_id))
        if cursor.rowcount != 1: raise KeyError(occurrence_id)
        db.execute('INSERT INTO status_history(occurrence_id,status,recorded_at,completed_at) VALUES(?,?,?,?)',
                   (occurrence_id,status,now,completed_at))
def timeline(db, day, local_time):
    rows = db.execute('SELECT id,scheduled,title,category,status FROM occurrence WHERE day=? ORDER BY scheduled,id',(day,)).fetchall()
    if not rows: return (None,None,None)
    index = next((i for i,r in enumerate(rows) if r[1]>local_time),len(rows))-1
    if index<0: return (None,None,rows[0])
    return (rows[index-1] if index else None,rows[index],rows[index+1] if index+1<len(rows) else None)

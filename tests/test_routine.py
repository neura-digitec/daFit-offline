import sqlite3
import unittest
from core.routine import initialize, mark, timeline
class RoutineTest(unittest.TestCase):
    def setUp(self):
        self.db=sqlite3.connect(':memory:')
        initialize(self.db)
        self.db.executemany('INSERT INTO occurrence(day,scheduled,title,category) VALUES(?,?,?,?)',[
            ('2026-12-10','04:00','Wake up','Routine'),
            ('2026-12-10','07:00','Water','Water'),
            ('2026-12-10','09:00','Tablet','Medicine')])
    def test_timeline(self):
        self.assertEqual([r[2] for r in timeline(self.db,'2026-12-10','08:00')],['Wake up','Water','Tablet'])
        self.assertIsNone(timeline(self.db,'2026-12-10','03:00')[1])
    def test_explicit_status_and_history(self):
        mark(self.db,1,'DONE','2026-12-10T04:05:00','2026-12-10T04:00:00')
        mark(self.db,1,'NOT_DONE','2026-12-10T05:00:00')
        self.assertEqual(self.db.execute('SELECT status,completed_at FROM occurrence WHERE id=1').fetchone(),('NOT_DONE',None))
        self.assertEqual(self.db.execute('SELECT COUNT(*) FROM status_history').fetchone()[0],2)
if __name__=='__main__': unittest.main()

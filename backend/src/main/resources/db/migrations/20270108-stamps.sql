-- New pictures on the stamps of the profile page. Everybody gets the one that comes closest to the old choice.
-- Run in the current application database after 20270107-rooms.sql. Safe to run again.
ALTER TABLE users ALTER COLUMN stamp SET DEFAULT 'sail';

UPDATE users SET stamp = CASE stamp
    WHEN 'meadow' THEN 'sail' WHEN 'maple' THEN 'bike' WHEN 'snow' THEN 'tent' WHEN 'home' THEN 'case'
    WHEN 'greenhouse' THEN 'castle' WHEN 'balloon' THEN 'palm' WHEN 'star' THEN 'scope' WHEN 'aurora' THEN 'light'
  END
WHERE stamp IN ('meadow', 'maple', 'snow', 'home', 'greenhouse', 'balloon', 'star', 'aurora');

-- Pictures behind the conversation for prepared scenarios that still shared one. A picture chosen by hand stays.
-- Run in the current application database after 20270106-experience.sql. Safe to run again.
SET NAMES utf8mb4;

UPDATE scenarios SET room = CASE code
    WHEN 'public-debate' THEN 'classroom' WHEN 'ski-rental' THEN 'shop' WHEN 'new-neighbour' THEN 'yard'
    WHEN 'flat-viewing' THEN 'parlour' WHEN 'baking-class' THEN 'kitchen'
    WHEN 'party-small-talk' THEN 'club' WHEN 'lighthouse-keeper' THEN 'parlour' WHEN 'refund-call' THEN 'parlour'
  END
WHERE room IS NULL AND code IN ('public-debate', 'ski-rental', 'new-neighbour', 'flat-viewing', 'baking-class',
                                'party-small-talk', 'lighthouse-keeper', 'refund-call');

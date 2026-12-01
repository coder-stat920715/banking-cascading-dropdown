INSERT INTO country (id, code, name, active) VALUES
(1,'IN','India',true),(2,'US','United States',true),(3,'GB','United Kingdom',true),
(4,'CA','Canada',true),(5,'AU','Australia',true)
ON CONFLICT (id) DO NOTHING;

INSERT INTO state (id, code, name, country_id, active) VALUES
(1,'WB','West Bengal',1,true),(2,'MH','Maharashtra',1,true),(3,'DL','Delhi',1,true),
(4,'KA','Karnataka',1,true),(5,'TN','Tamil Nadu',1,true),(6,'TS','Telangana',1,true),
(7,'GJ','Gujarat',1,true),(8,'RJ','Rajasthan',1,true),
(9,'CA','California',2,true),(10,'NY','New York',2,true),(11,'TX','Texas',2,true),(12,'FL','Florida',2,true),
(13,'ENG','England',3,true),(14,'SCT','Scotland',3,true),(15,'WLS','Wales',3,true),
(16,'ON','Ontario',4,true),(17,'BC','British Columbia',4,true),(18,'QC','Quebec',4,true),
(19,'NSW','New South Wales',5,true),(20,'VIC','Victoria',5,true),(21,'QLD','Queensland',5,true)
ON CONFLICT (id) DO NOTHING;

SELECT setval(pg_get_serial_sequence('country','id'), GREATEST((SELECT COALESCE(MAX(id),1) FROM country),1));
SELECT setval(pg_get_serial_sequence('state','id'), GREATEST((SELECT COALESCE(MAX(id),1) FROM state),1));

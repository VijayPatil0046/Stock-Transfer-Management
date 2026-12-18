-- Seed Warehouses
INSERT INTO warehouses (id, code, name, address, active, created_at) VALUES
    ('11111111-1111-1111-1111-111111111101', 'BLR01', 'Bangalore Central Hub', 'Plot 42, Peenya Industrial Area, Bengaluru 560058', TRUE, now() - interval '30 days'),
    ('11111111-1111-1111-1111-111111111102', 'MUM01', 'Mumbai West Depot', 'Unit 9, Bhiwandi Logistics Park, Thane 421302', TRUE, now() - interval '28 days'),
    ('11111111-1111-1111-1111-111111111103', 'DEL01', 'Delhi North Facility', 'Sector 18, Kundli Industrial Estate, Sonipat 131028', TRUE, now() - interval '25 days');

-- Seed Products
INSERT INTO products (id, sku, name, unit, created_at) VALUES
    ('22222222-2222-2222-2222-222222222201', 'STL-PLT-10', 'Cold Rolled Steel Plate 10mm', 'pcs', now() - interval '25 days'),
    ('22222222-2222-2222-2222-222222222202', 'ALU-EXT-40', 'Anodized Aluminum Extrusion 40x40', 'pcs', now() - interval '25 days'),
    ('22222222-2222-2222-2222-222222222203', 'BRG-SKF-6205', 'Deep Groove Ball Bearing 6205-2RS', 'pcs', now() - interval '24 days'),
    ('22222222-2222-2222-2222-222222222204', 'BLT-M12-SS', 'M12 Stainless Hex Bolt Pack', 'box', now() - interval '24 days'),
    ('22222222-2222-2222-2222-222222222205', 'PNE-VLV-24V', '24V DC Solenoid Pneumatic Valve', 'pcs', now() - interval '22 days'),
    ('22222222-2222-2222-2222-222222222206', 'CBL-4C-25', 'Shielded Control Cable 4-Core 2.5mm', 'roll', now() - interval '20 days'),
    ('22222222-2222-2222-2222-222222222207', 'GSK-EPDM-50', 'EPDM Flange Gasket DN50', 'pcs', now() - interval '18 days'),
    ('22222222-2222-2222-2222-222222222208', 'LUB-ISO-68', 'Synthetic Hydraulic Oil ISO VG 68', 'drum', now() - interval '16 days'),
    ('22222222-2222-2222-2222-222222222209', 'SNS-IND-M18', 'Inductive Proximity Sensor M18 PNP', 'pcs', now() - interval '15 days');

-- Seed Warehouse Stock (consistent with active reserved transfers below)
INSERT INTO warehouse_stock (warehouse_id, product_id, quantity, reserved, version, updated_at) VALUES
    -- BLR01
    ('11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222201', 170, 0, 0, now() - interval '2 days'),
    ('11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222202', 120, 25, 0, now() - interval '1 day'),
    ('11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222203', 350, 0, 0, now() - interval '2 days'),
    ('11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222204', 180, 0, 0, now() - interval '10 days'),
    ('11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222205', 45, 10, 0, now() - interval '1 day'),
    ('11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222206', 6, 0, 0, now() - interval '4 days'),
    ('11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222209', 80, 0, 0, now() - interval '3 days'),

    -- MUM01
    ('11111111-1111-1111-1111-111111111102', '22222222-2222-2222-2222-222222222201', 90, 0, 0, now() - interval '2 days'),
    ('11111111-1111-1111-1111-111111111102', '22222222-2222-2222-2222-222222222202', 8, 0, 0, now() - interval '6 days'),
    ('11111111-1111-1111-1111-111111111102', '22222222-2222-2222-2222-222222222203', 150, 0, 0, now() - interval '2 days'),
    ('11111111-1111-1111-1111-111111111102', '22222222-2222-2222-2222-222222222204', 160, 40, 0, now() - interval '12 hours'),
    ('11111111-1111-1111-1111-111111111102', '22222222-2222-2222-2222-222222222207', 220, 60, 0, now() - interval '12 hours'),
    ('11111111-1111-1111-1111-111111111102', '22222222-2222-2222-2222-222222222208', 14, 0, 0, now() - interval '5 days'),

    -- DEL01
    ('11111111-1111-1111-1111-111111111103', '22222222-2222-2222-2222-222222222205', 5, 0, 0, now() - interval '8 days'),
    ('11111111-1111-1111-1111-111111111103', '22222222-2222-2222-2222-222222222206', 40, 8, 0, now() - interval '3 hours'),
    ('11111111-1111-1111-1111-111111111103', '22222222-2222-2222-2222-222222222207', 95, 0, 0, now() - interval '9 days'),
    ('11111111-1111-1111-1111-111111111103', '22222222-2222-2222-2222-222222222208', 22, 0, 0, now() - interval '7 days'),
    ('11111111-1111-1111-1111-111111111103', '22222222-2222-2222-2222-222222222209', 35, 12, 0, now() - interval '3 hours');

-- Seed Transfers
INSERT INTO stock_transfers (id, transfer_number, source_warehouse_id, destination_warehouse_id, status, notes, requested_by, version, created_at, updated_at, completed_at) VALUES
    ('33333333-3333-3333-3333-333333333301', 'TRF-20261215-0001', '11111111-1111-1111-1111-111111111101', '11111111-1111-1111-1111-111111111102', 'COMPLETED', 'Quarterly western hub replenishment', 'Arjun Mehta', 3, now() - interval '3 days', now() - interval '2 days', now() - interval '2 days'),
    ('33333333-3333-3333-3333-333333333302', 'TRF-20261216-0002', '11111111-1111-1111-1111-111111111101', '11111111-1111-1111-1111-111111111103', 'IN_TRANSIT', 'Urgent assembly line allocation for Delhi', 'Priya Nair', 2, now() - interval '2 days', now() - interval '1 day', NULL),
    ('33333333-3333-3333-3333-333333333303', 'TRF-20261216-0003', '11111111-1111-1111-1111-111111111102', '11111111-1111-1111-1111-111111111103', 'APPROVED', 'Fastener and gasket restock', 'Rohan Kulkarni', 1, now() - interval '1 day', now() - interval '12 hours', NULL),
    ('33333333-3333-3333-3333-333333333304', 'TRF-20261217-0004', '11111111-1111-1111-1111-111111111103', '11111111-1111-1111-1111-111111111101', 'PENDING', 'Control cable & sensor rebalance', 'Sneha Verma', 0, now() - interval '3 hours', now() - interval '3 hours', NULL),
    ('33333333-3333-3333-3333-333333333305', 'TRF-20261215-0005', '11111111-1111-1111-1111-111111111102', '11111111-1111-1111-1111-111111111101', 'REJECTED', 'Duplicate oil transfer request', 'Vikram Rao', 1, now() - interval '4 days', now() - interval '3 days 18 hours', NULL),
    ('33333333-3333-3333-3333-333333333306', 'TRF-20261216-0006', '11111111-1111-1111-1111-111111111101', '11111111-1111-1111-1111-111111111102', 'CANCELLED', 'Client order rescheduled', 'Arjun Mehta', 1, now() - interval '36 hours', now() - interval '30 hours', NULL);

-- Seed Transfer Items
INSERT INTO stock_transfer_items (id, transfer_id, product_id, quantity) VALUES
    ('44444444-4444-4444-4444-444444444401', '33333333-3333-3333-3333-333333333301', '22222222-2222-2222-2222-222222222201', 30),
    ('44444444-4444-4444-4444-444444444402', '33333333-3333-3333-3333-333333333301', '22222222-2222-2222-2222-222222222203', 50),
    ('44444444-4444-4444-4444-444444444403', '33333333-3333-3333-3333-333333333302', '22222222-2222-2222-2222-222222222202', 25),
    ('44444444-4444-4444-4444-444444444404', '33333333-3333-3333-3333-333333333302', '22222222-2222-2222-2222-222222222205', 10),
    ('44444444-4444-4444-4444-444444444405', '33333333-3333-3333-3333-333333333303', '22222222-2222-2222-2222-222222222204', 40),
    ('44444444-4444-4444-4444-444444444406', '33333333-3333-3333-3333-333333333303', '22222222-2222-2222-2222-222222222207', 60),
    ('44444444-4444-4444-4444-444444444407', '33333333-3333-3333-3333-333333333304', '22222222-2222-2222-2222-222222222206', 8),
    ('44444444-4444-4444-4444-444444444408', '33333333-3333-3333-3333-333333333304', '22222222-2222-2222-2222-222222222209', 12),
    ('44444444-4444-4444-4444-444444444409', '33333333-3333-3333-3333-333333333305', '22222222-2222-2222-2222-222222222208', 5),
    ('44444444-4444-4444-4444-444444444410', '33333333-3333-3333-3333-333333333306', '22222222-2222-2222-2222-222222222209', 15);

-- Seed Transfer Status History
INSERT INTO transfer_status_history (id, transfer_id, from_status, to_status, comment, changed_at) VALUES
    ('55555555-5555-5555-5555-555555555501', '33333333-3333-3333-3333-333333333301', NULL, 'PENDING', 'Transfer submitted for Q4 replenishment', now() - interval '3 days'),
    ('55555555-5555-5555-5555-555555555502', '33333333-3333-3333-3333-333333333301', 'PENDING', 'APPROVED', 'Approved by Bengaluru operations', now() - interval '2 days 20 hours'),
    ('55555555-5555-5555-5555-555555555503', '33333333-3333-3333-3333-333333333301', 'APPROVED', 'IN_TRANSIT', 'Dispatched via dedicated truck KA-01-HG-4421', now() - interval '2 days 14 hours'),
    ('55555555-5555-5555-5555-555555555504', '33333333-3333-3333-3333-333333333301', 'IN_TRANSIT', 'COMPLETED', 'Received & verified at Mumbai dock', now() - interval '2 days'),

    ('55555555-5555-5555-5555-555555555505', '33333333-3333-3333-3333-333333333302', NULL, 'PENDING', 'Urgent Delhi assembly line request', now() - interval '2 days'),
    ('55555555-5555-5555-5555-555555555506', '33333333-3333-3333-3333-333333333302', 'PENDING', 'APPROVED', 'Priority approval granted', now() - interval '1 day 18 hours'),
    ('55555555-5555-5555-5555-555555555507', '33333333-3333-3333-3333-333333333302', 'APPROVED', 'IN_TRANSIT', 'Handed over to regional express', now() - interval '1 day'),

    ('55555555-5555-5555-5555-555555555508', '33333333-3333-3333-3333-333333333303', NULL, 'PENDING', 'Scheduled restock submitted', now() - interval '1 day'),
    ('55555555-5555-5555-5555-555555555509', '33333333-3333-3333-3333-333333333303', 'PENDING', 'APPROVED', 'Ready for loading bay assignment', now() - interval '12 hours'),

    ('55555555-5555-5555-5555-555555555510', '33333333-3333-3333-3333-333333333304', NULL, 'PENDING', 'Control cable & sensor rebalance', now() - interval '3 hours'),

    ('55555555-5555-5555-5555-555555555511', '33333333-3333-3333-3333-333333333305', NULL, 'PENDING', 'Oil transfer submitted', now() - interval '4 days'),
    ('55555555-5555-5555-5555-555555555512', '33333333-3333-3333-3333-333333333305', 'PENDING', 'REJECTED', 'Duplicate request; BLR01 sourced locally', now() - interval '3 days 18 hours'),

    ('55555555-5555-5555-5555-555555555513', '33333333-3333-3333-3333-333333333306', NULL, 'PENDING', 'Submitted for client dispatch', now() - interval '36 hours'),
    ('55555555-5555-5555-5555-555555555514', '33333333-3333-3333-3333-333333333306', 'PENDING', 'CANCELLED', 'Cancelled after schedule change', now() - interval '30 hours');

-- Seed Stock Movements (opening adjustments + completed TRF-0001 movements)
INSERT INTO stock_movements (id, warehouse_id, product_id, type, quantity_change, quantity_before, quantity_after, transfer_id, reason, created_at) VALUES
    ('66666666-6666-6666-6666-666666666601', '11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222201', 'ADJUSTMENT', 200, 0, 200, NULL, 'Opening inventory count', now() - interval '15 days'),
    ('66666666-6666-6666-6666-666666666602', '11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222203', 'ADJUSTMENT', 400, 0, 400, NULL, 'Opening inventory count', now() - interval '15 days'),
    ('66666666-6666-6666-6666-666666666603', '11111111-1111-1111-1111-111111111102', '22222222-2222-2222-2222-222222222201', 'ADJUSTMENT', 60, 0, 60, NULL, 'Opening inventory count', now() - interval '15 days'),
    ('66666666-6666-6666-6666-666666666604', '11111111-1111-1111-1111-111111111102', '22222222-2222-2222-2222-222222222203', 'ADJUSTMENT', 100, 0, 100, NULL, 'Opening inventory count', now() - interval '15 days'),
    ('66666666-6666-6666-6666-666666666605', '11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222201', 'TRANSFER_OUT', -30, 200, 170, '33333333-3333-3333-3333-333333333301', 'Transfer TRF-20261215-0001 completed', now() - interval '2 days'),
    ('66666666-6666-6666-6666-666666666606', '11111111-1111-1111-1111-111111111102', '22222222-2222-2222-2222-222222222201', 'TRANSFER_IN', 30, 60, 90, '33333333-3333-3333-3333-333333333301', 'Transfer TRF-20261215-0001 completed', now() - interval '2 days'),
    ('66666666-6666-6666-6666-666666666607', '11111111-1111-1111-1111-111111111101', '22222222-2222-2222-2222-222222222203', 'TRANSFER_OUT', -50, 400, 350, '33333333-3333-3333-3333-333333333301', 'Transfer TRF-20261215-0001 completed', now() - interval '2 days'),
    ('66666666-6666-6666-6666-666666666608', '11111111-1111-1111-1111-111111111102', '22222222-2222-2222-2222-222222222203', 'TRANSFER_IN', 50, 100, 150, '33333333-3333-3333-3333-333333333301', 'Transfer TRF-20261215-0001 completed', now() - interval '2 days');

SELECT setval('transfer_number_seq', 10);

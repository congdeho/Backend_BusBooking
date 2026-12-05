UPDATE driver_shifts
SET status = 'CONFIRMED'
WHERE status = 'ASSIGNED' AND note = 'DEMO trip shift';

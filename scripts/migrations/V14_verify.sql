SELECT COUNT(*) AS payment_count,
       COALESCE(SUM(CASE WHEN status = 'SUCCESS' THEN amount ELSE 0 END), 0) AS successful_amount
FROM payments;

SELECT merchant_reference, COUNT(*) AS duplicate_count
FROM payments
WHERE merchant_reference IS NOT NULL
GROUP BY merchant_reference
HAVING COUNT(*) > 1;

SELECT COUNT(*) AS invalid_version_count
FROM payments
WHERE version IS NULL;

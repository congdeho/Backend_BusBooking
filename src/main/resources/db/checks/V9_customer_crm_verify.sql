SELECT COUNT(*) AS customer_users FROM users u LEFT JOIN roles r ON r.role_id=u.role_id WHERE r.role_name='CUSTOMER';
SELECT COUNT(*) AS customer_profiles FROM customer_profiles;
SELECT code FROM permissions WHERE code IN ('customer.read','customer.manage','customer.pii.read','customer.export') ORDER BY code;
SELECT user_id, COUNT(*) AS duplicate_profiles FROM customer_profiles GROUP BY user_id HAVING COUNT(*) > 1;

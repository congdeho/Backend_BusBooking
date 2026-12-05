import { LockOutlined, MailOutlined } from '@ant-design/icons';
import { Alert, Button, Card, Form, Input, Typography } from 'antd';
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../shared/auth/AuthContext';

export function LoginPage() {
  const [error, setError] = useState('');
  const { login } = useAuth();
  const navigate = useNavigate();
  async function submit(values: { email: string; password: string }) {
    setError('');
    try { await login(values.email, values.password); navigate('/'); }
    catch (e) { setError(e instanceof Error ? e.message : 'Không thể đăng nhập'); }
  }
  return <div className="login-page">
    <Card className="login-card">
      <Typography.Title level={2}>BusBooking Admin</Typography.Title>
      <Typography.Paragraph type="secondary">Điều hành chuyến xe, bán vé và tài chính trên một hệ thống.</Typography.Paragraph>
      {error && <Alert type="error" showIcon message={error} />}
      <Form layout="vertical" onFinish={submit} requiredMark={false}>
        <Form.Item name="email" label="Email" rules={[{ required: true }, { type: 'email' }]}><Input size="large" prefix={<MailOutlined />} autoComplete="username" /></Form.Item>
        <Form.Item name="password" label="Mật khẩu" rules={[{ required: true }]}><Input.Password size="large" prefix={<LockOutlined />} autoComplete="current-password" /></Form.Item>
        <Button block size="large" type="primary" htmlType="submit">Đăng nhập</Button>
      </Form>
    </Card>
  </div>;
}

import { Card, Col, Row, Statistic, Typography } from 'antd'
import { useAuth } from '../auth/AuthContext'

export default function DashboardPage() {
  const { user } = useAuth()
  return (
    <>
      <Typography.Title level={4}>ようこそ、{user?.displayName} さん</Typography.Title>
      <Row gutter={16}>
        {['本日の入荷予定', '本日の出荷予定', '在庫アラート'].map((title) => (
          <Col key={title} xs={24} md={8}>
            <Card>
              <Statistic title={title} value="—" />
            </Card>
          </Col>
        ))}
      </Row>
    </>
  )
}

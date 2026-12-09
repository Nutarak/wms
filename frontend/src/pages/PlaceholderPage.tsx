import { Card, Empty } from 'antd'

/** まだ実装していない画面。 */
export default function PlaceholderPage({ title }: { title: string }) {
  return (
    <Card title={title}>
      <Empty description="この画面は準備中です" />
    </Card>
  )
}

import { App as AntApp, ConfigProvider } from 'antd'
import jaJP from 'antd/locale/ja_JP'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './auth/AuthContext'
import './index.css'
import AppLayout from './layouts/AppLayout'
import DashboardPage from './pages/DashboardPage'
import LoginPage from './pages/LoginPage'
import PlaceholderPage from './pages/PlaceholderPage'

const pages: [path: string, title: string][] = [
  ['/inbound', '入荷管理'],
  ['/outbound', '出荷管理'],
  ['/inventory', '在庫照会'],
  ['/stocktake', '棚卸'],
  ['/master/items', '商品マスタ'],
  ['/master/locations', 'ロケーションマスタ'],
  ['/master/partners', '取引先マスタ'],
]

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <ConfigProvider locale={jaJP}>
      <AntApp style={{ height: '100%' }}>
        <AuthProvider>
          <BrowserRouter>
            <Routes>
              <Route path="/login" element={<LoginPage />} />
              <Route element={<AppLayout />}>
                <Route index element={<DashboardPage />} />
                {pages.map(([path, title]) => (
                  <Route key={path} path={path} element={<PlaceholderPage title={title} />} />
                ))}
              </Route>
              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </BrowserRouter>
        </AuthProvider>
      </AntApp>
    </ConfigProvider>
  </StrictMode>,
)

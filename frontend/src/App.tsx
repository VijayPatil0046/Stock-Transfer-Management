import { Navigate, Route, Routes, useParams } from "react-router-dom";
import { useAuth, AuthProvider, RequireAuth, PublicOnly } from "./auth/AuthContext";
import Layout from "./components/Layout";
import AdminAuditPage from "./pages/AdminAuditPage";
import AdminUsersPage from "./pages/AdminUsersPage";
import DashboardPage from "./pages/DashboardPage";
import InventoryPage from "./pages/InventoryPage";
import LoginPage from "./pages/LoginPage";
import ProductsPage from "./pages/ProductsPage";
import TransferDetailPage from "./pages/TransferDetailPage";
import TransferFormPage from "./pages/TransferFormPage";
import TransfersPage from "./pages/TransfersPage";
import WarehouseDetailPage from "./pages/WarehouseDetailPage";
import WarehousesPage from "./pages/WarehousesPage";

export default function App() {
  return (
    <AuthProvider>
      <Routes>
        <Route path="login" element={<PublicOnly><LoginPage /></PublicOnly>} />
        <Route element={<RequireAuth><Layout /></RequireAuth>}>
          <Route index element={<DashboardPage />} />
          <Route path="warehouses" element={<RequireAuth adminOnly><WarehousesPage /></RequireAuth>} />
          <Route path="warehouses/:id" element={<WarehouseRoute />} />
          <Route path="my-warehouse" element={<MyWarehouseRoute />} />
          <Route path="my-stock-movements" element={<MyStockMovementsRoute />} />
          <Route path="inventory" element={<RequireAuth adminOnly><InventoryPage /></RequireAuth>} />
          <Route path="products" element={<ProductsPage />} />
          <Route path="transfers" element={<TransfersPage />} />
          <Route path="transfers/new" element={<TransferFormPage />} />
          <Route path="transfers/:id" element={<TransferDetailPage />} />
          <Route path="admin/users" element={<RequireAuth adminOnly><AdminUsersPage /></RequireAuth>} />
          <Route path="admin/audit" element={<RequireAuth adminOnly><AdminAuditPage /></RequireAuth>} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Route>
      </Routes>
    </AuthProvider>
  );
}

function WarehouseRoute() {
  const { id = "" } = useParams();
  const { user } = useAuth();
  if (user?.role === "WAREHOUSE_MANAGER" && id !== user.warehouseId) {
    return <Navigate to="/my-warehouse" replace />;
  }
  return <WarehouseDetailPage />;
}

function MyWarehouseRoute() {
  const { user } = useAuth();
  if (!user?.warehouseId) return <Navigate to="/" replace />;
  return <Navigate to={`/warehouses/${user.warehouseId}`} replace />;
}

function MyStockMovementsRoute() {
  const { user } = useAuth();
  if (!user?.warehouseId) return <Navigate to="/" replace />;
  return <Navigate to={`/warehouses/${user.warehouseId}#stock-movements`} replace />;
}

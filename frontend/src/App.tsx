import { Navigate, Route, Routes } from "react-router-dom";
import Layout from "./components/Layout";
import DashboardPage from "./pages/DashboardPage";
import ProductsPage from "./pages/ProductsPage";
import TransferDetailPage from "./pages/TransferDetailPage";
import TransferFormPage from "./pages/TransferFormPage";
import TransfersPage from "./pages/TransfersPage";
import WarehouseDetailPage from "./pages/WarehouseDetailPage";
import WarehousesPage from "./pages/WarehousesPage";

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<DashboardPage />} />
        <Route path="warehouses" element={<WarehousesPage />} />
        <Route path="warehouses/:id" element={<WarehouseDetailPage />} />
        <Route path="products" element={<ProductsPage />} />
        <Route path="transfers" element={<TransfersPage />} />
        <Route path="transfers/new" element={<TransferFormPage />} />
        <Route path="transfers/:id" element={<TransferDetailPage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}

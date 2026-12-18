import { useState } from "react";
import { NavLink, Outlet, useLocation } from "react-router-dom";
import { ArrowLeftRight, Boxes, ClipboardList, LayoutDashboard, LogOut, Menu, Moon, ScrollText, Sun, UserRoundCog, Warehouse as WarehouseIcon, X } from "lucide-react";
import { useAuth } from "../auth/AuthContext";
import { useToast } from "./Toast";

export default function Layout() {
  const { user, signOut } = useAuth();
  const toast = useToast();
  const [menuOpen, setMenuOpen] = useState(false);
  const [dark, setDark] = useState(() => localStorage.getItem("stm-theme") === "dark");
  const location = useLocation();
  const isAdmin = user?.role === "ADMIN";
  const navigation = isAdmin ? [
    { to: "/", label: "Dashboard", icon: LayoutDashboard, end: true },
    { to: "/warehouses", label: "Warehouses", icon: WarehouseIcon },
    { to: "/inventory", label: "Inventory", icon: ClipboardList },
    { to: "/products", label: "Products", icon: Boxes },
    { to: "/transfers", label: "Transfers", icon: ArrowLeftRight },
    { to: "/admin/users", label: "User management", icon: UserRoundCog },
    { to: "/admin/audit", label: "Audit log", icon: ScrollText },
  ] : [
    { to: "/", label: "Dashboard", icon: LayoutDashboard, end: true },
    { to: "/my-warehouse", label: "My warehouse", icon: WarehouseIcon },
    { to: "/my-stock-movements", label: "Stock movements", icon: ScrollText },
    { to: "/products", label: "Products", icon: Boxes },
    { to: "/transfers", label: "Transfers", icon: ArrowLeftRight },
  ];
  const title = location.pathname.startsWith("/admin/users") ? "User management"
    : location.pathname.startsWith("/admin/audit") ? "Audit log"
      : location.pathname.startsWith("/inventory") ? "Inventory"
        : location.pathname.startsWith("/my-warehouse") || location.pathname.startsWith("/my-stock-movements") || location.pathname.startsWith("/warehouses") ? "Warehouses"
    : location.pathname.startsWith("/products") ? "Products"
      : location.pathname.startsWith("/transfers") ? "Stock transfers" : "Overview";

  function toggleTheme() {
    const next = !dark;
    setDark(next);
    document.documentElement.classList.toggle("dark", next);
    localStorage.setItem("stm-theme", next ? "dark" : "light");
  }

  async function handleSignOut() {
    try {
      await signOut();
    } catch {
      toast.error("This browser was signed out, but the server could not invalidate the session.");
    }
  }

  const sidebar = (
    <div className="flex h-full flex-col">
      <div className="flex h-[76px] items-center gap-3 border-b border-slate-200 px-5">
        <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-teal-600 text-white"><ArrowLeftRight className="h-5 w-5" /></div>
        <div>
          <p className="text-sm font-bold text-slate-900">StockFlow</p>
          <p className="text-xs text-slate-500">Transfer operations</p>
        </div>
        {menuOpen && <button className="ml-auto rounded-lg p-2 text-slate-500 lg:hidden" onClick={() => setMenuOpen(false)} aria-label="Close navigation"><X className="h-5 w-5" /></button>}
      </div>
      <nav className="flex-1 space-y-1 px-3 py-5">
        <p className="px-3 pb-2 text-[10px] font-bold uppercase tracking-[0.16em] text-slate-400">Workspace</p>
        {navigation.map(({ to, label, icon: Icon, end }) => (
          <NavLink
            key={to}
            to={to}
            end={end}
            onClick={() => setMenuOpen(false)}
            className={({ isActive }) => `flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition ${isActive ? "bg-teal-50 text-teal-700" : "text-slate-600 hover:bg-slate-100 hover:text-slate-900"}`}
          >
            <Icon className="h-[18px] w-[18px]" />
            {label}
          </NavLink>
        ))}
      </nav>
      <div className="border-t border-slate-200 p-4">
        <div className="flex items-center gap-3 rounded-xl bg-slate-50 p-3">
          <div className="flex h-9 w-9 items-center justify-center rounded-full bg-teal-100 text-xs font-bold text-teal-800">{user?.name.split(/\s+/).map((part) => part[0]).slice(0, 2).join("").toUpperCase()}</div>
          <div className="min-w-0 flex-1"><p className="truncate text-sm font-semibold text-slate-800">{user?.name}</p><p className="truncate text-xs text-slate-500">{isAdmin ? "Administrator" : user?.warehouseCode}</p></div>
        </div>
        <button className="mt-3 flex w-full items-center gap-2 rounded-lg px-3 py-2 text-sm font-medium text-slate-500 hover:bg-slate-100 hover:text-slate-900" onClick={() => void handleSignOut()}><LogOut className="h-4 w-4" /> Sign out</button>
      </div>
    </div>
  );

  return (
    <div className={dark ? "dark" : ""}>
      <div className="min-h-screen bg-slate-50 text-slate-900 transition-colors dark:bg-slate-950 dark:text-slate-100">
        <aside className="fixed inset-y-0 left-0 z-30 hidden w-64 border-r border-slate-200 bg-white lg:block">{sidebar}</aside>
        {menuOpen && <div className="fixed inset-0 z-40 bg-slate-950/30 lg:hidden" onClick={() => setMenuOpen(false)}><aside className="h-full w-72 bg-white shadow-xl" onClick={(event) => event.stopPropagation()}>{sidebar}</aside></div>}
        <div className="lg:pl-64">
          <header className="sticky top-0 z-20 flex h-[76px] items-center justify-between border-b border-slate-200 bg-white/95 px-4 backdrop-blur sm:px-8">
            <div className="flex items-center gap-3">
              <button className="rounded-lg p-2 text-slate-500 hover:bg-slate-100 lg:hidden" onClick={() => setMenuOpen(true)} aria-label="Open navigation"><Menu className="h-5 w-5" /></button>
              <div><p className="text-xs font-medium text-slate-400">StockFlow / {title}</p><p className="mt-0.5 text-sm font-semibold text-slate-800">{title}</p></div>
            </div>
            <button className="rounded-lg border border-slate-200 p-2 text-slate-500 hover:bg-slate-50" onClick={toggleTheme} aria-label="Toggle dark theme">{dark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}</button>
          </header>
          <main className="mx-auto max-w-[1440px] px-4 py-6 sm:px-8 sm:py-8"><Outlet /></main>
        </div>
      </div>
    </div>
  );
}

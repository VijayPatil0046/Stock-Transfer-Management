import { type FormEvent, useState } from "react";
import { Eye, EyeOff, PackageCheck } from "lucide-react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";

export default function LoginPage() {
  const navigate = useNavigate();
  const { signIn } = useAuth();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [visible, setVisible] = useState(false);
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setError("");
    setSaving(true);
    try {
      await signIn(email.trim(), password);
      navigate("/", { replace: true });
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not sign in");
    } finally {
      setSaving(false);
    }
  }

  return (
    <main className="flex min-h-screen items-center justify-center bg-slate-50 px-4 py-10">
      <section className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-7 shadow-card sm:p-9">
        <div className="mb-7 flex items-center gap-3">
          <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-teal-600 text-white"><PackageCheck className="h-5 w-5" /></div>
          <div><p className="text-lg font-bold text-slate-900">StockFlow</p><p className="text-sm text-slate-500">Sign in to your workspace</p></div>
        </div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900">Welcome back</h1>
        <p className="mt-1 text-sm text-slate-500">No registration is needed or available.</p>
        <div role="note" className="mt-5 rounded-lg border border-teal-100 bg-teal-50 px-3 py-3 text-sm text-teal-900">
          <p>Admins: sign in with the seeded administrator account configured for this deployment. Look for sign in section in README.md for details. </p>
          <p className="mt-2">Warehouse managers: use the login credentials provided by your administrator.</p>
        </div>
        {error && <p role="alert" className="mt-5 rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-sm text-rose-800">{error}</p>}
        <form className="mt-6 space-y-4" onSubmit={submit}>
          <label className="block text-sm font-medium text-slate-700">Email
            <input className="field mt-2" type="email" autoComplete="username" required maxLength={254} value={email} onChange={(event) => setEmail(event.target.value)} />
          </label>
          <label className="block text-sm font-medium text-slate-700">Password
            <span className="relative mt-2 block">
              <input className="field pr-11" type={visible ? "text" : "password"} autoComplete="current-password" required value={password} onChange={(event) => setPassword(event.target.value)} />
              <button type="button" className="absolute inset-y-0 right-0 px-3 text-slate-400 hover:text-slate-700" aria-label={visible ? "Hide password" : "Show password"} onClick={() => setVisible((value) => !value)}>{visible ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}</button>
            </span>
          </label>
          <button className="primary-button w-full justify-center py-2.5" disabled={saving}>{saving ? "Signing in…" : "Sign in"}</button>
        </form>
        <p className="mt-6 text-center text-xs text-slate-400">Access is provisioned by a StockFlow administrator.</p>
        <Link className="sr-only" to="/setup">Initial setup</Link>
      </section>
    </main>
  );
}

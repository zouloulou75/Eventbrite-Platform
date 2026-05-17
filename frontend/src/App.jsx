import { BrowserRouter, Navigate, Outlet, Route, Routes } from "react-router-dom";
import AppShell from "./app/AppShell";
import { AuthProvider, useAuth } from "./context/AuthContext";
import ToastContainer from "./components/ui/ToastContainer";
import AuthPage from "./pages/AuthPage";
import DashboardPage from "./pages/DashboardPage";
import EventDetailPage from "./pages/EventDetailPage";
import HomePage from "./pages/HomePage";
import NotFoundPage from "./pages/NotFoundPage";
import StudioPage from "./pages/StudioPage";

function ProtectedRoute({ children, allowOrganizer = false, allowAdmin = false }) {
  const { auth, hasRole } = useAuth();

  if (!auth) {
    return <Navigate to="/auth" replace />;
  }

  if (allowAdmin && hasRole("ROLE_ADMIN")) {
    return children;
  }

  if (allowOrganizer && (hasRole("ROLE_ORGANIZER") || hasRole("ROLE_ADMIN"))) {
    return children;
  }

  if (!allowAdmin && !allowOrganizer) {
    return children;
  }

  return <Navigate to="/dashboard" replace />;
}

function Layout() {
  return (
    <AppShell>
      <Outlet />
    </AppShell>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <ToastContainer />
        <Routes>
          <Route element={<Layout />}>
            <Route path="/" element={<HomePage />} />
            <Route path="/events/:eventId" element={<EventDetailPage />} />
            <Route path="/auth" element={<AuthPage />} />
            <Route
              path="/dashboard"
              element={(
                <ProtectedRoute>
                  <DashboardPage />
                </ProtectedRoute>
              )}
            />
            <Route
              path="/studio"
              element={(
                <ProtectedRoute allowOrganizer allowAdmin>
                  <StudioPage />
                </ProtectedRoute>
              )}
            />
            <Route path="*" element={<NotFoundPage />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}

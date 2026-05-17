import { createContext, useContext, useEffect, useState } from "react";
import { clearStoredAuth, loadStoredAuth, persistAuth } from "../lib/api";
import { api } from "../lib/client";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [auth, setAuthState] = useState(loadStoredAuth());
  const [profile, setProfile] = useState(null);
  const [booting, setBooting] = useState(true);

  useEffect(() => {
    async function bootstrap() {
      if (!auth?.userId) {
        setProfile(null);
        setBooting(false);
        return;
      }

      try {
        const response = await api.users.getById(auth.userId, auth);
        setProfile(response.data);
      } catch (err) {
        console.error("Bootstrap profile failed:", err);
        if (err.status === 401 || err.status === 403) {
          clearStoredAuth();
          setAuthState(null);
          setProfile(null);
        }
      } finally {
        setBooting(false);
      }
    }

    void bootstrap();
  }, [auth?.userId]);

  function login(nextAuth) {
    persistAuth(nextAuth);
    setAuthState(nextAuth);
  }

  function logout() {
    clearStoredAuth();
    setAuthState(null);
    setProfile(null);
  }

  function hasRole(role) {
    return auth?.roles?.includes(role) || false;
  }

  return (
    <AuthContext.Provider
      value={{
        auth,
        profile,
        booting,
        login,
        logout,
        setProfile,
        hasRole
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}

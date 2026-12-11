import { useNavigate } from "react-router-dom";
import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from "react";
import { authApi } from "../api/endpoints";
import { getToken, setToken } from "../api/client";
import type { Account, Role } from "../api/types";

type AccountContext = {
  account?: Account;
  ready: boolean;
  login: (username: string, password: string) => Promise<Account>;
  logout: () => void;
  setAccount: (account: Account) => void;
};

const Context = createContext<AccountContext>({} as AccountContext);

export function AccountProvider({ children }: { children: ReactNode }) {
  const [account, setAccount] = useState<Account>();
  const [ready, setReady] = useState(false);
  const navigate = useNavigate();

  useEffect(() => {
    const onUnauthorized = () => {
      setAccount(undefined);
      navigate("/dang-nhap", { replace: true });
    };
    window.addEventListener("vju:unauthorized", onUnauthorized);
    return () => window.removeEventListener("vju:unauthorized", onUnauthorized);
  }, [navigate]);

  useEffect(() => {
    if (!getToken()) {
      setReady(true);
      return;
    }
    authApi
      .me()
      .then(setAccount)
      .catch(() => setToken(null))
      .finally(() => setReady(true));
  }, []);

  const login = useCallback(async (username: string, password: string) => {
    const result = await authApi.login(username, password);
    setToken(result.token);
    setAccount(result.account);
    return result.account;
  }, []);

  const logout = useCallback(() => {
    setToken(null);
    setAccount(undefined);
  }, []);

  return <Context.Provider value={{ account, ready, login, logout, setAccount }}>{children}</Context.Provider>;
}

export const useAccount = () => useContext(Context);

export const ROLE_HOME: Record<Role, string> = {
  "sinh-vien": "/sinh-vien/tong-quan",
  "giang-vien": "/giang-vien/tong-quan",
  "truong-nhom-hp": "/truong-nhom-hp/tong-quan",
  "truong-khoa": "/truong-khoa/tong-quan",
  admin: "/admin/tai-khoan",
};

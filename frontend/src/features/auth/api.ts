import { apiFetch } from "@/lib/api";

export interface LoginRequest {
  email: string;
  password: string;
}

export interface TokenResponse {
  access_token: string;
  token_type: string;
  expires_in: number;
}

export interface CurrentUser {
  id: number;
  email: string;
  full_name: string | null;
  role: string;
  is_active: boolean;
}

export function login(payload: LoginRequest) {
  return apiFetch<TokenResponse>("/auth/login", { method: "POST", body: payload });
}

export function fetchMe() {
  return apiFetch<CurrentUser>("/users/me");
}

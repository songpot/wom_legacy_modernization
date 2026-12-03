"use client";

import { createContext, useContext } from "react";
import type { User } from "@/lib/types";

const SessionContext = createContext<User | null>(null);

export const SessionProvider = SessionContext.Provider;

export function useSession(): User | null {
  return useContext(SessionContext);
}

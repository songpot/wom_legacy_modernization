"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";

/**
 * Legacy login screen (Realtime PROV). Mock only: no credentials are checked and
 * no session is created — the Login button simply opens the Event Search screen.
 */
export default function LoginPage() {
  const router = useRouter();
  const [user, setUser] = useState("");
  const [password, setPassword] = useState("");

  const handleSubmit = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    router.push("/event-info/event");
  };

  return (
    <main className="wom-login" data-testid="login-page">
      <form className="wom-login__card" onSubmit={handleSubmit}>
        <div className="wom-login__title">Realtime PROV</div>
        <div className="wom-login__body">
          <input
            aria-label="user"
            autoComplete="username"
            className="wom-login__input"
            data-testid="login-user"
            onChange={(event) => setUser(event.target.value)}
            placeholder="user"
            value={user}
          />
          <input
            aria-label="password"
            autoComplete="current-password"
            className="wom-login__input"
            data-testid="login-password"
            onChange={(event) => setPassword(event.target.value)}
            placeholder="password"
            type="password"
            value={password}
          />
          <button className="wom-login__submit" data-testid="login-submit" type="submit">
            Login
          </button>
        </div>
      </form>
    </main>
  );
}

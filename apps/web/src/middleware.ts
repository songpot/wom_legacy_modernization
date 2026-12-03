import { NextResponse, type NextRequest } from "next/server";

const SESSION_COOKIE = "wom_session";

export function middleware(request: NextRequest) {
  const hasSession = request.cookies.has(SESSION_COOKIE);

  if (!hasSession && request.nextUrl.pathname !== "/login") {
    const login = new URL("/login", request.url);
    return NextResponse.redirect(login);
  }

  if (hasSession && request.nextUrl.pathname === "/login") {
    return NextResponse.redirect(new URL("/credits", request.url));
  }

  return NextResponse.next();
}

export const config = {
  matcher: ["/credits/:path*", "/profile", "/login"],
};

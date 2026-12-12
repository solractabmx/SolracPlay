import type { Metadata } from "next";
import "./globals.css";
export const metadata: Metadata = {
  title: "SolracPlay",
  description: "Películas, series y televisión gratuita autorizada."
};
export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="es"><body>{children}</body></html>;
}

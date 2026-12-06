import { Building2, LayoutDashboard, Settings, Tags, Wallet, type LucideIcon } from "lucide-react";

export interface ItemNav {
  href: string;
  label: string;
  icon: LucideIcon;
}

export const NAV_PRINCIPAL: ItemNav[] = [
  { href: "/", label: "Dashboard", icon: LayoutDashboard },
  { href: "/obras", label: "Obras", icon: Building2 },
  { href: "/financeiro", label: "Financeiro", icon: Wallet },
  { href: "/centros-custo", label: "Centros de Custo", icon: Tags },
];

export const NAV_CONTA: ItemNav[] = [{ href: "/configuracoes", label: "Configurações", icon: Settings }];

export function ativo(pathname: string, href: string): boolean {
  return href === "/" ? pathname === "/" : pathname === href || pathname.startsWith(`${href}/`);
}

export function tituloDaRota(pathname: string): string {
  if (pathname.startsWith("/obras/")) return "Detalhes da obra";
  return [...NAV_PRINCIPAL, ...NAV_CONTA].find((i) => ativo(pathname, i.href))?.label ?? "Gestão de Obras";
}

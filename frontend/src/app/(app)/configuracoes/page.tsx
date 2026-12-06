"use client";

import { Palette, UserCircle, Users as UsersIcon } from "lucide-react";
import { useState } from "react";
import { AparenciaForm } from "@/components/configuracoes/AparenciaForm";
import { MinhaConta } from "@/components/configuracoes/MinhaConta";
import { Usuarios } from "@/components/configuracoes/Usuarios";
import { PageHeader } from "@/components/ui";
import { useAuth } from "@/providers/AuthProvider";

type Aba = "conta" | "aparencia" | "usuarios";

export default function ConfiguracoesPage() {
  const { isAdmin } = useAuth();
  const [aba, setAba] = useState<Aba>("conta");

  const abas = [
    { id: "conta" as const, rotulo: "Minha conta", icon: UserCircle },
    ...(isAdmin
      ? [
          { id: "aparencia" as const, rotulo: "Aparência", icon: Palette },
          { id: "usuarios" as const, rotulo: "Usuários", icon: UsersIcon },
        ]
      : []),
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Configurações"
        description={isAdmin ? "Sua conta, a identidade visual da empresa e os usuários." : "Seus dados e sua senha."}
      />
      <div role="tablist" aria-label="Seções de configurações" className="flex gap-1 overflow-x-auto border-b border-slate-200 scrollbar-none">
        {abas.map(({ id, rotulo, icon: Icon }) => (
          <button
            key={id}
            role="tab"
            id={`aba-${id}`}
            aria-selected={aba === id}
            aria-controls={`painel-${id}`}
            onClick={() => setAba(id)}
            className={`-mb-px flex items-center gap-2 whitespace-nowrap border-b-2 px-4 py-3 text-sm font-medium transition ${
              aba === id ? "border-brand-600 text-slate-900" : "border-transparent text-slate-500 hover:text-slate-800"
            }`}
          >
            <Icon className="h-4 w-4" aria-hidden />
            {rotulo}
          </button>
        ))}
      </div>
      <div role="tabpanel" id={`painel-${aba}`} aria-labelledby={`aba-${aba}`}>
        {aba === "conta" && <MinhaConta />}
        {aba === "aparencia" && isAdmin && <AparenciaForm />}
        {aba === "usuarios" && isAdmin && <Usuarios />}
      </div>
    </div>
  );
}

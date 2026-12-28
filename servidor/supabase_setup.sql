-- Escolta Subterránea · tablas para cuentas, partidas en la nube y ranking
-- Pegar completo en Supabase > SQL Editor > New query > Run

create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  nombre text not null check (char_length(nombre) between 2 and 20),
  creado timestamptz not null default now()
);

create table if not exists public.partidas (
  user_id uuid primary key references auth.users(id) on delete cascade default auth.uid(),
  datos jsonb not null default '{}'::jsonb,
  actualizado timestamptz not null default now()
);

create table if not exists public.records (
  user_id uuid not null references public.profiles(id) on delete cascade default auth.uid(),
  nivel text not null,
  puntaje int not null check (puntaje between 0 and 1000),
  tiempo real not null check (tiempo >= 0),
  actualizado timestamptz not null default now(),
  primary key (user_id, nivel)
);
create index if not exists records_rank on public.records (nivel, puntaje desc, tiempo asc);

alter table public.profiles enable row level security;
alter table public.partidas enable row level security;
alter table public.records  enable row level security;

-- perfiles: todos ven los nombres (para el ranking); cada uno edita solo el suyo
create policy "perfiles visibles" on public.profiles for select using (true);
create policy "crear mi perfil" on public.profiles for insert with check (auth.uid() = id);
create policy "editar mi perfil" on public.profiles for update using (auth.uid() = id) with check (auth.uid() = id);

-- partidas: privadas, cada uno solo la suya
create policy "leer mi partida" on public.partidas for select using (auth.uid() = user_id);
create policy "crear mi partida" on public.partidas for insert with check (auth.uid() = user_id);
create policy "editar mi partida" on public.partidas for update using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- ranking: todos lo ven; cada uno escribe solo sus marcas
create policy "ranking visible" on public.records for select using (true);
create policy "crear mis marcas" on public.records for insert with check (auth.uid() = user_id);
create policy "editar mis marcas" on public.records for update using (auth.uid() = user_id) with check (auth.uid() = user_id);

grant select on public.profiles, public.records to anon, authenticated;
grant insert, update on public.profiles, public.partidas, public.records to authenticated;
grant select on public.partidas to authenticated;

-- Eliminar cuenta (Google Play): ver servidor/eliminar_cuenta.sql

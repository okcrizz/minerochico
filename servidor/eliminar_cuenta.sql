-- Minero Chico · función para que cada jugador elimine su propia cuenta (requisito de Google Play)
-- Pegar completo en Supabase > SQL Editor > New query > Run (una sola vez).
-- Borra sus marcas del ranking, su partida en la nube, su perfil y su usuario de auth.users.

create or replace function public.delete_my_account()
returns void
language plpgsql
security definer
set search_path = public, auth
as $$
declare
  uid uuid := auth.uid();
begin
  if uid is null then
    raise exception 'No hay sesión iniciada';
  end if;
  delete from public.records  where user_id = uid;
  delete from public.partidas where user_id = uid;
  delete from public.profiles where id = uid;
  delete from auth.users      where id = uid;   -- también cierra todas sus sesiones
end;
$$;

revoke all on function public.delete_my_account() from public, anon;
grant execute on function public.delete_my_account() to authenticated;

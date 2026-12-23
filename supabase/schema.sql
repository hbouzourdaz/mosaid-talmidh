-- لوحة التحكم: مزودو الذكاء الاصطناعي وإصدارات التطبيق.
create table public.providers (
  id bigint generated always as identity primary key,
  position int not null default 10,
  name text not null,
  kind text not null check (kind in ('gemini','openai')),
  base_url text not null check (base_url like 'https://%'),
  model text not null,
  vision boolean not null default true,
  builtin_key text check (builtin_key in ('gemini','groq')),
  api_key text,
  enabled boolean not null default true,
  updated_at timestamptz not null default now(),
  check (api_key is not null or builtin_key is not null)
);
create table public.releases (
  version_code int primary key check (version_code > 0),
  version_name text not null,
  file_name text not null check (file_name ~ '^[A-Za-z0-9._-]+\.apk$'),
  sha256 text check (sha256 is null or sha256 ~ '^[0-9a-f]{64}$'),
  notes text not null default '',
  mandatory boolean not null default true,
  published boolean not null default false,
  created_at timestamptz not null default now()
);
alter table public.providers enable row level security;
alter table public.releases enable row level security;
revoke all on public.providers, public.releases from anon, authenticated;

-- المدخل العلني الوحيد
create function public.app_config(v int default 0) returns jsonb language sql stable security definer set search_path = '' as $$
  select jsonb_build_object(
    'providers', coalesce((select jsonb_agg(jsonb_build_object('name',p.name,'kind',p.kind,'base_url',p.base_url,'model',p.model,'vision',p.vision,'builtin',p.builtin_key,'key',nullif(btrim(p.api_key),'')) order by p.position, p.id) from public.providers p where p.enabled), '[]'::jsonb),
    'release', (select jsonb_build_object('code',r.version_code,'name',r.version_name,'file',r.file_name,'sha256',r.sha256,'notes',r.notes) from public.releases r where r.published and r.version_code > v order by r.version_code desc limit 1),
    'must', exists (select 1 from public.releases r where r.published and r.mandatory and r.version_code > v)
  )
$$;
revoke all on function public.app_config(int) from public;
grant execute on function public.app_config(int) to anon, authenticated;

insert into storage.buckets(id,name,public) values ('apk','apk',true);

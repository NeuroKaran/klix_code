export const config = {
  runtime: 'edge',
};

const CLERK_FRONTEND_API = 'https://frontend-api.clerk.services';

export default async function handler(request) {
  const url = new URL(request.url);

  // Extract forwarded path whether Vercel preserves /__clerk/... or maps :path* to __clerk_path.
  let targetPath = '';
  if (url.searchParams.has('__clerk_path')) {
    const clerkPath = url.searchParams.get('__clerk_path') || '';
    targetPath = clerkPath ? `/${clerkPath.replace(/^\/+/, '')}` : '';
    url.searchParams.delete('__clerk_path');
  } else if (url.pathname.startsWith('/__clerk')) {
    targetPath = url.pathname.slice('/__clerk'.length);
  }

  const query = url.searchParams.toString();
  const targetUrl = `${CLERK_FRONTEND_API}${targetPath}${query ? `?${query}` : ''}`;

  const proxyUrl =
    process.env.CLERK_PROXY_URL || `https://${url.host}/__clerk`;
  const secretKey = process.env.CLERK_SECRET_KEY || '';

  if (!secretKey) {
    return new Response(
      JSON.stringify({ error: 'CLERK_SECRET_KEY is not configured on Vercel.' }),
      {
        status: 500,
        headers: { 'Content-Type': 'application/json' },
      }
    );
  }

  const headers = new Headers(request.headers);
  headers.set('Clerk-Proxy-Url', proxyUrl);
  headers.set('Clerk-Secret-Key', secretKey);
  headers.set('X-Forwarded-Host', url.host);
  headers.set('X-Forwarded-Proto', 'https');

  const clientIp =
    request.headers.get('x-real-ip') ||
    request.headers.get('x-forwarded-for');
  if (clientIp) {
    headers.set('X-Forwarded-For', clientIp);
  }

  headers.delete('host');

  const hasBody = !['GET', 'HEAD'].includes(request.method);
  const proxyResponse = await fetch(targetUrl, {
    method: request.method,
    headers,
    body: hasBody ? request.body : undefined,
    redirect: 'manual',
    ...(hasBody ? { duplex: 'half' } : {}),
  });

  return new Response(proxyResponse.body, {
    status: proxyResponse.status,
    statusText: proxyResponse.statusText,
    headers: new Headers(proxyResponse.headers),
  });
}


import {
  AngularNodeAppEngine,
  createNodeRequestHandler,
  isMainModule,
  writeResponseToNodeResponse,
} from '@angular/ssr/node';
import express from 'express';
import { join } from 'node:path';

process.env['NG_ALLOWED_HOSTS'] ??= 'localhost';

const browserDistFolder = join(import.meta.dirname, '../browser');

const app = express();
const angularApp = new AngularNodeAppEngine();

/**
 * Example Express Rest API endpoints can be defined here.
 * Uncomment and define endpoints as necessary.
 *
 * Example:
 * ```ts
 * app.get('/api/{*splat}', (req, res) => {
 *   // Handle API request
 * });
 * ```
 */

const apiUrl = process.env['API_URL'] ?? 'http://localhost:8080';

function proxyTo(stripPrefix: string) {
  return async (req: express.Request, res: express.Response) => {
    const targetPath = stripPrefix
      ? req.originalUrl.slice(stripPrefix.length)
      : req.originalUrl;
    try {
      const upstream = await fetch(`${apiUrl}${targetPath}`, {
        headers: { accept: req.get('accept') ?? '*/*' },
      });
      res.status(upstream.status);
      for (const header of ['content-type', 'cache-control']) {
        const value = upstream.headers.get(header);
        if (value) {
          res.setHeader(header, value);
        }
      }
      res.send(Buffer.from(await upstream.arrayBuffer()));
    } catch {
      res
        .status(502)
        .json({ title: 'Bad Gateway', status: 502, detail: 'backend unreachable' });
    }
  };
}

app.use('/bff', proxyTo('/bff'));
app.use('/media', proxyTo(''));

/**
 * Serve static files from /browser
 */
app.use(
  express.static(browserDistFolder, {
    maxAge: '1y',
    index: false,
    redirect: false,
  }),
);

/**
 * Handle all other requests by rendering the Angular application.
 */
app.use((req, res, next) => {
  angularApp
    .handle(req)
    .then((response) =>
      response ? writeResponseToNodeResponse(response, res) : next(),
    )
    .catch(next);
});

/**
 * Start the server if this module is the main entry point, or it is ran via PM2.
 * The server listens on the port defined by the `PORT` environment variable, or defaults to 4000.
 */
if (isMainModule(import.meta.url) || process.env['pm_id']) {
  const port = process.env['PORT'] || 4000;
  app.listen(port, (error) => {
    if (error) {
      throw error;
    }

    console.log(`Node Express server listening on http://localhost:${port}`);
  });
}

/**
 * Request handler used by the Angular CLI (for dev-server and during build) or Firebase Cloud Functions.
 */
export const reqHandler = createNodeRequestHandler(app);

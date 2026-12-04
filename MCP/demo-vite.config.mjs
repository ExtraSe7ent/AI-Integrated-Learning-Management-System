// Vite config for the demo launcher: serves FE against the demo backend. Loads Vite from FE's own dependencies.
import {fileURLToPath, pathToFileURL} from 'node:url';
import {createRequire} from 'node:module';
const fe = fileURLToPath(new URL('../FE/', import.meta.url));
const requireFromFe = createRequire(fe + 'package.json');
const {defineConfig} = await import(pathToFileURL(requireFromFe.resolve('vite')).href);
const {default: react} = await import(pathToFileURL(requireFromFe.resolve('@vitejs/plugin-react')).href);
export default defineConfig({root: fe, plugins: [react()], server: {host: '127.0.0.1', port: 15174, strictPort: true, proxy: {'/api': 'http://127.0.0.1:18081'}}});

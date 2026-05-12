# SupportDesk Lite Frontend

Separate React/Vite frontend for the SupportDesk Lite API.

## Run

Start the backend first from the repo root:

```bash
docker compose up --build
```

Then start the frontend:

```bash
cd frontend
npm install
npm run dev
```

The frontend will be available at `http://localhost:5173`.

By default, Vite proxies `/api` and `/actuator` to `http://localhost:8080`.
Set `VITE_API_BASE_URL=http://localhost:8080` only if you want the browser to call the backend directly instead of using the dev proxy.

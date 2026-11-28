# Frontend

Frontend React + TypeScript construit avec Vite.

## Structure

```text
src/
├── app/          # Composition de l’application et configuration globale
├── assets/       # Images, icônes et autres fichiers statiques
├── components/   # Composants d’interface réutilisables
├── features/     # Fonctionnalités métier regroupées par domaine
├── hooks/        # Hooks React partagés
├── pages/        # Écrans associés aux routes
├── services/     # Accès API et intégrations externes
├── styles/       # Styles globaux et variables CSS
├── types/        # Types TypeScript partagés
└── main.tsx      # Point d’entrée React
```

Les éléments propres à une fonctionnalité restent dans `features/`; les
composants véritablement partagés vont dans `components/`. Les appels au backend
doivent passer par `services/`.

## Commandes

- `npm run dev` : démarrer le serveur de développement
- `npm run build` : vérifier les types et produire le build
- `npm run lint` : lancer Oxlint

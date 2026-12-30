/** Le front ne connaît que deux adresses : la Gateway (toutes les API) et Keycloak (connexion). */
export const environment = {
  gatewayUrl: 'http://localhost:8080',
  keycloak: { url: 'http://localhost:8180', realm: 'cityfix', clientId: 'cityfix-web' },
};

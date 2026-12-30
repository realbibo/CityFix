# CityFix sur le hotspot

Tous les postes doivent utiliser la même version du projet. Les anciens réglages EUREKA_URL et RABBIT_HOST des clients sont remplacés par GATEWAY_HOST.

## Hôte (Youssef)

Démarrer Eureka sur 8761 et RabbitMQ sur 5672, puis lancer api-gateway avec ces variables PowerShell dans son terminal uniquement.

~~~powershell
$env:RELAY_BIND='172.20.10.2'
$env:REGISTRY_HOST='127.0.0.1'
$env:BROKER_HOST='127.0.0.1'
$env:EUREKA_URL='http://127.0.0.1:8761/eureka/'
$env:EUREKA_INSTANCE_HOSTNAME='172.20.10.2'
mvn spring-boot:run
~~~

Adapter les IP après reconnexion. La Gateway se connecte directement aux deux serveurs pour éviter une boucle. Les relais TCP 18761 et 15673 ne valident pas de JWT. Restreindre les accès réseau aux postes de confiance du groupe. Le protocole AMQP conserve les identifiants RabbitMQ. Ces connexions sont en clair dans la configuration de démo.

## Chaque service client, y compris sur le PC hôte

~~~powershell
$env:GATEWAY_HOST='172.20.10.2'
$env:EUREKA_INSTANCE_HOSTNAME='172.20.10.3' # remplacer par son IPv4 Wi-Fi
$env:CONFIG_URL='http://172.20.10.2:8888'
mvn spring-boot:run
~~~

Pour FastAPI, définir les mêmes variables avant de lancer Uvicorn. Avec le profil Docker ai seul, définir AI_GATEWAY_HOST sur l'IP de la Gateway. Avec le profil apps complet, les noms internes Docker sont déjà configurés.

Tester http://172.20.10.2:18761/eureka/apps puis GET http://172.20.10.2:8080/api/interventions/plan/{id} avec un jeton AGENT ou ADMIN. Intervention relaie Authorization à la route /api/reports/{id} de la Gateway. GATEWAY_URL permet de remplacer la base HTTP si le port diffère de 8080.

Pour une démo sur une seule machine, les relais écoutent par défaut sur 127.0.0.1. Les clients doivent attendre le démarrage de la Gateway. Une panne de la Gateway interrompt les trois flux.

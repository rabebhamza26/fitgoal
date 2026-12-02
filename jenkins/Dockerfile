FROM jenkins/jenkins:lts-jdk21

USER root

# Installation de Docker CLI pour que Jenkins puisse lancer des conteneurs
RUN apt-get update && apt-get install -y docker.io && rm -rf /var/lib/apt/lists/*

# On repasse sur l'utilisateur Jenkins pour des raisons de sécurité
USER jenkins
# PawlyApp

PawlyApp is an Android application developed with **Kotlin** and **Jetpack Compose** as a final project for the **Software Engineering II** course.

The application allows users to browse information about different dog breeds through a simple and intuitive interface. Breed data is retrieved from a **GitHub Gist**, which is used as the project's data source.

## Features

- Login screen
- Navigation between multiple screens
- Bottom navigation bar
- MVVM architecture
- Dog breed information retrieval from a GitHub Gist
- Modern Android development with Jetpack Compose

## Technologies Used

- Kotlin
- Jetpack Compose
- Navigation Compose
- ViewModel
- GitHub Gist
- Android Studio

## Installation and Usage

1. Clone the repository:

```bash
git clone https://github.com/LeslieSc/PawlyApp
```

2. Open the project in Android Studio.

3. Sync the Gradle files.

4. Build and run the application on an Android emulator or physical device.

5. Log in and navigate through the application using the bottom navigation menu.

### Backend local de Cuenta Pawly

Con BDpawlyapp en el puerto 4000, el mismo APK Debug usa `http://10.0.2.2:4000/` en el emulador de Android Studio y `http://127.0.0.1:4000/` en un celular conectado por ADB. Para el celular, configura el reenvío al conectar el dispositivo. Usa el identificador que muestra `adb devices -l`.

```sh
adb -s SERIAL_DEL_CELULAR reverse tcp:4000 tcp:4000
```

Deja `PAWLY_GRAPHQL_URL` sin definir en `local.properties` para usar la selección automática. Si defines esa propiedad, se usa la URL indicada. Release requiere una URL HTTPS explícita.

## Team Members

- Argel Gonzalez
- Rebeca Garcia
- Leslie Sosa

## Academic Information

**Course:** Software Engineering II  
**Project Type:** Final Project

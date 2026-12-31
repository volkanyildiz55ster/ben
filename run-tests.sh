#!/bin/sh
P=src/com/volkanyildiz/asistan; J=/usr/share/java/json-android.jar
rm -rf /tmp/t && javac -nowarn -encoding utf-8 -cp $J -d /tmp/t $P/Brain.java $P/Sim.java $P/Gemini.java $P/Weather.java $P/Theme.java $P/English.java $P/Wake.java $P/History.java $P/Info.java $P/Persona.java $P/Speech.java $P/ReminderParser.java $P/Translation.java $P/HomeApi.java $P/RingStore.java test/*.java && for t in BrainTest SimTest GeminiTest WeatherTest InfoTest ReminderTest HomeTest RingTest; do java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp /tmp/t:$J $t || exit 1; done

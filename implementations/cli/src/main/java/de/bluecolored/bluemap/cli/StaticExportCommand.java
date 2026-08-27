/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package de.bluecolored.bluemap.cli;

import de.bluecolored.bluemap.core.util.Key;
import org.apache.commons.cli.*;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

final class StaticExportCommand {
    private StaticExportCommand() {}

    static void run(String[] args) throws Exception {
        Options options = options();
        CommandLine command = new DefaultParser().parse(options, args);
        if (command.hasOption("help")) {
            new HelpFormatter().printHelp("java -jar bluemap-cli.jar export [options]", options);
            return;
        }
        require(command, "world");
        require(command, "output");
        require(command, "minecraft-version");

        Set<Key> dimensions = new LinkedHashSet<>();
        String dimensionArgument = command.getOptionValue("dimensions");
        if (dimensionArgument != null)
            Arrays.stream(dimensionArgument.split(",")).map(String::trim).filter(value -> !value.isEmpty())
                    .map(Key::parse).forEach(dimensions::add);

        String targetName = command.getOptionValue("target", "generic").replace('-', '_').toUpperCase(Locale.ROOT);
        StaticExportService.Target target;
        try {
            target = StaticExportService.Target.valueOf(targetName);
        } catch (IllegalArgumentException exception) {
            throw new ParseException("Unknown target: " + command.getOptionValue("target"));
        }

        int threads = 0;
        if (command.hasOption("threads")) {
            try {
                threads = Integer.parseInt(command.getOptionValue("threads"));
            } catch (NumberFormatException exception) {
                throw new ParseException("--threads must be a positive integer");
            }
            if (threads < 1) throw new ParseException("--threads must be a positive integer");
        }

        new StaticExportService().export(new StaticExportService.Request(
                Path.of(command.getOptionValue("world")),
                Path.of(command.getOptionValue("output")),
                command.getOptionValue("minecraft-version"),
                command.hasOption("config") ? Path.of(command.getOptionValue("config")) : null,
                dimensions,
                target,
                threads,
                !command.hasOption("no-cave-culling"),
                command.hasOption("force")
        ));
    }

    private static void require(CommandLine command, String option) throws ParseException {
        if (!command.hasOption(option)) throw new ParseException("Missing required option: --" + option);
    }

    private static Options options() {
        Options options = new Options();
        options.addOption(Option.builder().longOpt("world").hasArg().argName("save-dir").build());
        options.addOption(Option.builder().longOpt("output").hasArg().argName("site-dir").build());
        options.addOption(Option.builder().longOpt("minecraft-version").hasArg().argName("version").build());
        options.addOption(Option.builder().longOpt("config").hasArg().argName("config-dir").build());
        options.addOption(Option.builder().longOpt("dimensions").hasArg().argName("id,id,...").build());
        options.addOption(Option.builder().longOpt("target").hasArg().argName("generic|github-pages|cloudflare-pages").build());
        options.addOption(Option.builder().longOpt("threads").hasArg().argName("n").build());
        options.addOption(Option.builder().longOpt("no-cave-culling").build());
        options.addOption(Option.builder().longOpt("force").build());
        options.addOption(Option.builder("h").longOpt("help").build());
        return options;
    }
}

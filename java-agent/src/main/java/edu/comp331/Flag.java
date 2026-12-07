package edu.comp331;

/**
 * Represents a command-line flag.
 * 
 * @param name        name of the flag.
 *                    used in the command line as --name
 * @param shorthand   shorthand version of the flag.
 *                    used in the command line as -shorthand
 * @param description Short description of the flag
 */
public record Flag(String name, String shorthand, String description) {

}

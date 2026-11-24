CXX      = g++
CXXFLAGS = -std=c++17 -Wall -Wextra -Iinclude -MMD -MP
EXE      = $(if $(filter Windows_NT,$(OS)),.exe,)
TARGET   = build/game_store$(EXE)
SRC      = $(wildcard src/*.cpp) $(wildcard src/*/*.cpp)
OBJ      = $(SRC:%.cpp=build/%.o)

all: $(TARGET)

$(TARGET): $(OBJ)
	@mkdir -p build
	$(CXX) $(CXXFLAGS) -o $@ $(OBJ)

build/%.o: %.cpp
	@mkdir -p $(dir $@)
	$(CXX) $(CXXFLAGS) -c $< -o $@

run: $(TARGET)
	cd .. && ./cpp/$(TARGET)

clean:
	rm -rf build

-include $(OBJ:.o=.d)

.PHONY: all run clean
